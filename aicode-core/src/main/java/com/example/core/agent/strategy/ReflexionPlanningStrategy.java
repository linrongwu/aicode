package com.example.core.agent.strategy;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Reflexion 规划策略（反思式）
 */
public class ReflexionPlanningStrategy implements PlanningStrategy {

    @Override
    public PlanResult execute(String userMessage,
                               Function<String, String> executor,
                               BiFunction<String, String, EvalResult> evaluator,
                               int maxRounds) {
        String lastResponse = null;
        String currentInput = userMessage;
        int rounds = 0;
        StringBuilder history = new StringBuilder();

        try {
            for (int i = 0; i < maxRounds; i++) {
                rounds++;
                lastResponse = executor.apply(currentInput);

                EvalResult eval = evaluator.apply(userMessage, lastResponse);
                if (!eval.needsImprovement()) {
                    return new PlanResult(lastResponse, rounds, true);
                }

                history.append("Round ").append(i + 1).append(": ")
                    .append(eval.improvementHint() != null ? eval.improvementHint() : "Needs improvement")
                    .append("\n");

                currentInput = "Original request: " + userMessage + "\n\n" +
                    "Previous attempts:\n" + history + "\n" +
                    "Please provide an improved response.";
            }

            return new PlanResult(lastResponse, rounds, lastResponse != null);
        } catch (Exception e) {
            return new PlanResult(lastResponse != null ? lastResponse : "Error: " + e.getMessage(), rounds, false);
        }
    }

    @Override
    public String getName() { return "reflexion"; }
}
