package com.example.core.agent.strategy;

/**
 * 反思评估策略接口
 *
 * 支持多种评估方式，可运行时切换：
 * - LLM 评估：使用 LLM 理解语义后评判（最准确，有 API 成本）
 * - 启发式评估：基于规则的快速评估（零成本，较粗糙）
 * - 无评估：跳过反思（最快，无质量保证）
 */
public interface ReflectionStrategy {

    /**
     * 评估结果
     */
    record EvaluationResult(
        double score,
        boolean needsImprovement,
        String improvementHint
    ) {}

    /**
     * 评估响应质量
     */
    EvaluationResult evaluate(String userRequest, String response, String model);

    /**
     * 策略名称
     */
    String getName();
}
