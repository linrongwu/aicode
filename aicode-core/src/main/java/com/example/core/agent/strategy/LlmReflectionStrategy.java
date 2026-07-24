package com.example.core.agent.strategy;

import com.example.core.llm.ChatMessage;
import com.example.core.llm.ChatRequest;
import com.example.core.llm.ChatResponse;
import com.example.core.llm.LLMClient;
import com.example.core.llm.LLMClientFactory;

import java.util.List;

/**
 * LLM 反思策略
 *
 * 使用 LLM 自身评估输出质量，最准确但有 API 成本。
 * 降级：LLM 调用失败时返回中等分数，不阻止流程。
 */
public class LlmReflectionStrategy implements ReflectionStrategy {

    private static final String EVALUATE_PROMPT = """
        You are a code quality evaluator. Assess the following AI response.

        User request: %s

        AI response:
        %s

        Evaluate on these criteria:
        1. Does it directly address the user's request?
        2. Is the information/code accurate?
        3. Is it complete enough?
        4. Are there any obvious errors or issues?

        Respond in this exact format (nothing else):
        SCORE: <0.0 to 1.0>
        VERDICT: <PASS or NEEDS_IMPROVEMENT>
        IMPROVEMENT: <specific improvement suggestion, or NONE>""";

    private final LLMClientFactory llmClientFactory;

    public LlmReflectionStrategy(LLMClientFactory llmClientFactory) {
        this.llmClientFactory = llmClientFactory;
    }

    @Override
    public EvaluationResult evaluate(String userRequest, String response, String model) {
        if (response == null || response.isBlank()) {
            return new EvaluationResult(0.0, true, "Please provide a response.");
        }

        // 不吞异常，让策略管理器的降级链处理
        return llmEvaluate(userRequest, response, model);
    }

    private EvaluationResult llmEvaluate(String userRequest, String response, String model) {
        LLMClient client = llmClientFactory.getClientForModel(model);
        String prompt = String.format(EVALUATE_PROMPT, userRequest, response);

        ChatRequest request = ChatRequest.builder()
            .model(model)
            .messages(List.of(ChatMessage.user(prompt)))
            .temperature(0.1)
            .maxTokens(500)
            .build();

        ChatResponse llmResponse = client.chat(request);
        return parseEvaluation(llmResponse.content());
    }

    private EvaluationResult parseEvaluation(String evalText) {
        double score = 0.5;
        boolean needsImprovement = true;
        String improvementHint = null;

        for (String line : evalText.split("\n")) {
            line = line.trim();
            if (line.startsWith("SCORE:")) {
                try {
                    score = Double.parseDouble(line.substring(6).trim());
                    score = Math.max(0.0, Math.min(1.0, score));
                } catch (NumberFormatException ignored) {}
            } else if (line.startsWith("VERDICT:")) {
                needsImprovement = line.contains("NEEDS_IMPROVEMENT");
            } else if (line.startsWith("IMPROVEMENT:")) {
                String hint = line.substring(12).trim();
                if (!"NONE".equals(hint) && !hint.isEmpty()) {
                    improvementHint = hint;
                }
            }
        }

        return new EvaluationResult(score, needsImprovement, improvementHint);
    }

    @Override
    public String getName() { return "llm"; }
}
