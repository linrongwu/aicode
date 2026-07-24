package com.example.core.agent.strategy;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 规划策略接口
 *
 * 定义 Agent 如何规划和执行任务。
 */
public interface PlanningStrategy {

    record PlanResult(String response, int roundsUsed, boolean success) {}

    record EvalResult(boolean needsImprovement, String improvementHint) {}

    /**
     * 执行规划循环
     *
     * @param userMessage 用户请求
     * @param executor 任务执行：输入消息 → 输出响应
     * @param evaluator 质量评估：(请求, 响应) → 评估结果
     * @param maxRounds 最大迭代轮数
     */
    PlanResult execute(
        String userMessage,
        Function<String, String> executor,
        BiFunction<String, String, EvalResult> evaluator,
        int maxRounds
    );

    String getName();
}
