package com.example.core.agent.strategy;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 直接执行策略（无规划）
 */
public class DirectPlanningStrategy implements PlanningStrategy {

    @Override
    public PlanResult execute(String userMessage,
                               Function<String, String> executor,
                               BiFunction<String, String, EvalResult> evaluator,
                               int maxRounds) {
        try {
            String response = executor.apply(userMessage);
            return new PlanResult(response, 1, true);
        } catch (Exception e) {
            return new PlanResult("Error: " + e.getMessage(), 1, false);
        }
    }

    @Override
    public String getName() { return "direct"; }
}
