package com.example.core.agent.strategy;

/**
 * 无反思策略
 *
 * 跳过评估，直接通过。最快但无质量保证。
 * 适用于：不需要反思的简单任务，或对延迟敏感的场景。
 */
public class NoReflectionStrategy implements ReflectionStrategy {

    @Override
    public EvaluationResult evaluate(String userRequest, String response, String model) {
        return new EvaluationResult(1.0, false, null);
    }

    @Override
    public String getName() { return "none"; }
}
