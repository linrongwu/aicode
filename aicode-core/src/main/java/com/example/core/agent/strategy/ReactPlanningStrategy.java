package com.example.core.agent.strategy;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * ReAct 规划策略（Reasoning + Acting 交替）
 */
public class ReactPlanningStrategy implements PlanningStrategy {

    @Override
    public PlanResult execute(String userMessage,
                               Function<String, String> executor,
                               BiFunction<String, String, EvalResult> evaluator,
                               int maxRounds) {
        String lastResponse = null;
        String currentInput = userMessage;
        int rounds = 0;

        try {
            for (int i = 0; i < maxRounds; i++) {
                rounds++;
                lastResponse = executor.apply(currentInput);

                EvalResult eval = evaluator.apply(userMessage, lastResponse);
                if (!eval.needsImprovement()) {
                    return new PlanResult(lastResponse, rounds, true);
                }

                currentInput = buildNextInput(userMessage, lastResponse, eval.improvementHint());
            }

            return new PlanResult(lastResponse, rounds, lastResponse != null);
        } catch (Exception e) {
            return new PlanResult(lastResponse != null ? lastResponse : "Error: " + e.getMessage(), rounds, false);
        }
    }

    private String buildNextInput(String original, String prev, String hint) {
        if (hint != null && !hint.isEmpty()) return hint;
        return "Previous response had issues. Original: " + original +
               "\nPrevious: " + prev + "\nPlease improve.";
    }

    @Override
    public String getName() { return "react"; }
}
