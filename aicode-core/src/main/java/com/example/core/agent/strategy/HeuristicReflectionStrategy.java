package com.example.core.agent.strategy;

/**
 * 启发式反思策略
 *
 * 基于规则的快速评估，零 API 成本，但较粗糙。
 * 降级：总是可用，无外部依赖。
 */
public class HeuristicReflectionStrategy implements ReflectionStrategy {

    @Override
    public EvaluationResult evaluate(String userRequest, String response, String model) {
        if (response == null || response.isBlank()) {
            return new EvaluationResult(0.0, true, "Empty response.");
        }

        double score = 1.0;

        if (response.length() < 50) {
            score -= 0.3;
        }

        if (response.contains("I don't know") || response.contains("I'm not sure")) {
            score -= 0.2;
        }

        if (response.contains("error") || response.contains("Error")) {
            score -= 0.1;
        }

        score = Math.max(0.0, Math.min(1.0, score));

        String hint = score < 0.7
            ? "Please provide a more complete and confident response."
            : null;

        return new EvaluationResult(score, score < 0.7, hint);
    }

    @Override
    public String getName() { return "heuristic"; }
}
