package com.example.core.harness;

import com.example.core.context.ContextManager;
import com.example.core.context.TokenCounter;
import com.example.core.context.strategy.SummarizationStrategyManager;
import com.example.core.llm.ChatMessage;
import com.example.core.llm.ChatRequest;
import com.example.core.llm.ChatResponse;
import com.example.core.llm.LLMClient;
import com.example.core.llm.LLMClientFactory;
import com.example.core.prompt.PromptManager;
import com.example.core.tool.ToolExecutor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Harness编排器
 *
 * 核心循环：
 *   构建 Prompt → 调用 LLM → 解析工具调用 → 执行工具 → 结果反馈 LLM → 重复
 */
public class HarnessOrchestrator {

    private static final int MAX_TOOL_ROUNDS = 10;

    private final TaskExecutor taskExecutor;
    private final MessageHandler messageHandler;
    private final PromptManager promptManager;
    private final ContextManager contextManager;
    private final ToolExecutor toolExecutor;
    private final LLMClientFactory llmClientFactory;
    private final SummarizationStrategyManager summarizationManager;

    // 当前使用的模型 ID
    private String currentModel = "glm-4-flash";

    // 当前使用的策略 ID
    private String currentStrategy = "single";

    public HarnessOrchestrator(TaskExecutor taskExecutor, MessageHandler messageHandler,
                               PromptManager promptManager, ContextManager contextManager,
                               ToolExecutor toolExecutor, LLMClientFactory llmClientFactory) {
        this.taskExecutor = taskExecutor;
        this.messageHandler = messageHandler;
        this.promptManager = promptManager;
        this.contextManager = contextManager;
        this.toolExecutor = toolExecutor;
        this.llmClientFactory = llmClientFactory;
        this.summarizationManager = new SummarizationStrategyManager(
            new com.example.core.context.strategy.LlmSummarizationStrategy(llmClientFactory));
    }

    public void setCurrentModel(String model) {
        this.currentModel = model;
    }

    public void setCurrentStrategy(String strategy) {
        this.currentStrategy = strategy;
    }

    /**
     * 处理用户消息（带工具调用循环）
     */
    public String processMessage(String sessionId, String userMessage) {
        messageHandler.processUserMessage(sessionId, userMessage);
        String contextSummary = messageHandler.buildContextSummary(sessionId, 10);
        String toolDescriptions = toolExecutor.getRegistry().buildToolDescriptions();

        // 通过 PromptManager 构建系统提示词
        Map<String, String> promptVars = new HashMap<>();
        promptVars.put("context", contextSummary);
        promptVars.put("tools", toolDescriptions);
        promptVars.put("user_request", userMessage);
        promptVars.put("tool_usage_hint",
            "To use a tool, respond with: <tool name=\"tool_name\" arguments={\"key\": \"value\"} />\n" +
            "You can use multiple tools in one response. After getting tool results, provide your final answer.");

        String systemPrompt;
        try {
            systemPrompt = promptManager.buildPrompt("system_base", currentStrategy, promptVars);
        } catch (Exception e) {
            // 降级：使用默认系统提示
            systemPrompt = "You are an AI coding assistant. Help users with programming tasks.\n\n" +
                "Context:\n" + contextSummary + "\n\n" + toolDescriptions;
        }

        // 构建消息列表
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(systemPrompt));
        messages.add(ChatMessage.user(userMessage));

        String response = null;
        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            // 上下文管理：摘要压缩 + Token 裁剪
            int currentTokens = TokenCounter.countMessages(messages);
            if (currentTokens > 80000) {
                // 先尝试摘要压缩旧消息（带降级）
                var summary = summarizationManager.summarize(messages, 6, currentModel);

                if (summary.summary() != null) {
                    // 摘要成功：将摘要注入 system prompt，然后裁剪旧消息
                    messages = buildMessagesWithSummary(systemPrompt, messages, summary.summary());
                } else {
                    // 摘要失败：直接裁剪
                    messages = TokenCounter.pruneToBudget(messages, 60000,
                        m -> m.role(), m -> m.content());
                }
            }

            // 调用 LLM
            ChatRequest request = ChatRequest.builder()
                .model(currentModel)
                .messages(messages)
                .temperature(0.7)
                .maxTokens(4096)
                .build();

            ChatResponse llmResponse = callLLM(request);
            response = llmResponse.content();

            // 如果没有工具调用，返回最终响应
            if (!toolExecutor.hasToolCalls(response)) {
                break;
            }

            // 执行工具调用
            String toolResults = toolExecutor.executeToolCalls(response);
            String cleanResponse = toolExecutor.stripToolCalls(response);

            // 将 assistant 的工具调用和工具结果加入消息列表
            messages.add(ChatMessage.assistant(response));
            messages.add(ChatMessage.user("Tool results:\n" + toolResults));

            response = cleanResponse;
        }

        messageHandler.saveAssistantMessage(sessionId, response);
        return response;
    }

    /**
     * 流式处理用户消息（逐 token 回调）
     */
    public String processMessageStreaming(String sessionId, String userMessage, Consumer<String> onToken) {
        messageHandler.processUserMessage(sessionId, userMessage);
        String contextSummary = messageHandler.buildContextSummary(sessionId, 10);
        String toolDescriptions = toolExecutor.getRegistry().buildToolDescriptions();

        Map<String, String> promptVars = new HashMap<>();
        promptVars.put("context", contextSummary);
        promptVars.put("tools", toolDescriptions);
        promptVars.put("user_request", userMessage);
        promptVars.put("tool_usage_hint",
            "To use a tool, respond with: <tool name=\"tool_name\" arguments={\"key\": \"value\"} />\n" +
            "You can use multiple tools in one response. After getting tool results, provide your final answer.");

        String systemPrompt;
        try {
            systemPrompt = promptManager.buildPrompt("system_base", currentStrategy, promptVars);
        } catch (Exception e) {
            systemPrompt = "You are an AI coding assistant.\n\nContext:\n" + contextSummary + "\n\n" + toolDescriptions;
        }

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(systemPrompt));
        messages.add(ChatMessage.user(userMessage));

        String response = null;
        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            // 上下文管理：摘要压缩 + Token 裁剪（与非流式路径一致）
            int currentTokens = TokenCounter.countMessages(messages);
            if (currentTokens > 80000) {
                var summary = summarizationManager.summarize(messages, 6, currentModel);
                if (summary.summary() != null) {
                    messages = buildMessagesWithSummary(systemPrompt, messages, summary.summary());
                } else {
                    messages = TokenCounter.pruneToBudget(messages, 60000,
                        m -> m.role(), m -> m.content());
                }
            }

            ChatRequest request = ChatRequest.builder()
                .model(currentModel)
                .messages(messages)
                .temperature(0.7)
                .maxTokens(4096)
                .stream(true)
                .build();

            // 流式调用
            TokenStreamHandler handler = new TokenStreamHandler(onToken);
            callLLMStreaming(request, handler);
            response = handler.awaitAndGet(120_000);

            if (!toolExecutor.hasToolCalls(response)) {
                break;
            }

            String toolResults = toolExecutor.executeToolCalls(response);
            String cleanResponse = toolExecutor.stripToolCalls(response);

            messages.add(ChatMessage.assistant(response));
            messages.add(ChatMessage.user("Tool results:\n" + toolResults));

            response = cleanResponse;
        }

        messageHandler.saveAssistantMessage(sessionId, response);
        return response;
    }

    /**
     * 兼容旧接口
     */
    public String processMessage(String message) {
        return processMessage("default", message);
    }

    /**
     * 调用 LLM（通过工厂获取对应的适配器）
     */
    private ChatResponse callLLM(ChatRequest request) {
        try {
            LLMClient client = llmClientFactory.getClientForModel(request.model());
            return client.chat(request);
        } catch (Exception e) {
            return ChatResponse.of("Error calling LLM: " + e.getMessage());
        }
    }

    private void callLLMStreaming(ChatRequest request, TokenStreamHandler handler) {
        try {
            LLMClient client = llmClientFactory.getClientForModel(request.model());
            client.chatStream(request, handler);
        } catch (Exception e) {
            handler.onError(e);
        }
    }

    /**
     * 构建带摘要的消息列表
     * 将摘要注入 system prompt，保留最近的消息，丢弃旧消息
     */
    private List<ChatMessage> buildMessagesWithSummary(String originalSystemPrompt,
                                                       List<ChatMessage> messages,
                                                       String summary) {
        // 在 system prompt 中追加摘要
        String enhancedSystemPrompt = originalSystemPrompt +
            "\n\n[Previous conversation summary]\n" + summary;

        List<ChatMessage> result = new ArrayList<>();
        result.add(ChatMessage.system(enhancedSystemPrompt));

        // 保留最近 6 条消息（不含 system）
        int keepCount = 6;
        int startIdx = Math.max(0, messages.size() - keepCount);
        for (int i = startIdx; i < messages.size(); i++) {
            ChatMessage msg = messages.get(i);
            if (!"system".equals(msg.role())) {
                result.add(msg);
            }
        }

        return result;
    }

    public TaskExecutor getTaskExecutor() { return taskExecutor; }
    public MessageHandler getMessageHandler() { return messageHandler; }
    public PromptManager getPromptManager() { return promptManager; }
    public ContextManager getContextManager() { return contextManager; }
    public ToolExecutor getToolExecutor() { return toolExecutor; }
    public LLMClientFactory getLlmClientFactory() { return llmClientFactory; }
    public String getCurrentModel() { return currentModel; }
}
