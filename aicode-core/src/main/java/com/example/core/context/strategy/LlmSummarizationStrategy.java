package com.example.core.context.strategy;

import com.example.core.llm.*;

import java.util.List;

/**
 * LLM 摘要策略
 *
 * 使用 LLM 将旧消息压缩为摘要。最准确，有 API 成本。
 * 降级：LLM 调用失败时返回 null（触发直接裁剪）。
 */
public class LlmSummarizationStrategy implements SummarizationStrategy {

    private static final String PROMPT = """
        Summarize the following conversation into a concise context note (max 500 chars).
        Preserve: user requirements, key decisions, code changes made, unresolved issues.
        Output ONLY the summary, no explanation.

        Conversation:
        %s""";

    private final LLMClientFactory llmClientFactory;

    public LlmSummarizationStrategy(LLMClientFactory llmClientFactory) {
        this.llmClientFactory = llmClientFactory;
    }

    @Override
    public SummaryResult summarize(List<ChatMessage> messages, int keepRecent, String model) {
        if (messages.size() <= keepRecent) return new SummaryResult(null, 0);

        int endIdx = messages.size() - keepRecent;
        List<ChatMessage> toSummarize = messages.subList(0, endIdx);

        if (toSummarize.size() < 4) return new SummaryResult(null, 0);

        String conversationText = formatMessages(toSummarize);
        String prompt = String.format(PROMPT, conversationText);

        // 不吞异常，让策略管理器的降级链处理
        LLMClient client = llmClientFactory.getClientForModel(model);
        ChatRequest request = ChatRequest.builder()
            .model(model)
            .messages(List.of(ChatMessage.user(prompt)))
            .temperature(0.3)
            .maxTokens(600)
            .build();

        ChatResponse response = client.chat(request);
        String summary = response.content().trim();

        if (summary.length() < 20) return new SummaryResult(null, 0);
        return new SummaryResult(summary, toSummarize.size());
    }

    private String formatMessages(List<ChatMessage> messages) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : messages) {
            if ("system".equals(msg.role())) continue;
            sb.append(msg.role()).append(": ").append(msg.content()).append("\n");
        }
        return sb.toString();
    }

    @Override
    public String getName() { return "llm"; }
}
