package com.example.core.agent.strategy;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 规划策略管理器
 *
 * 降级链：Reflexion → ReAct → Direct
 */
public class PlanningStrategyManager {

    private final Map<String, PlanningStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "reflexion";

    private static final String[] FALLBACK_CHAIN = {"reflexion", "react", "direct"};

    public PlanningStrategyManager() {
        registerStrategy(new ReflexionPlanningStrategy());
        registerStrategy(new ReactPlanningStrategy());
        registerStrategy(new DirectPlanningStrategy());
    }

    public void registerStrategy(PlanningStrategy strategy) {
        strategies.put(strategy.getName(), strategy);
    }

    public void setCurrentStrategy(String name) {
        if (strategies.containsKey(name)) this.currentStrategy = name;
    }

    public String getCurrentStrategy() { return currentStrategy; }

    public PlanningStrategy.PlanResult execute(
            String userMessage,
            Function<String, String> executor,
            BiFunction<String, String, PlanningStrategy.EvalResult> evaluator,
            int maxRounds) {

        int startIdx = 0;
        for (int i = 0; i < FALLBACK_CHAIN.length; i++) {
            if (FALLBACK_CHAIN[i].equals(currentStrategy)) { startIdx = i; break; }
        }

        for (int i = startIdx; i < FALLBACK_CHAIN.length; i++) {
            PlanningStrategy strategy = strategies.get(FALLBACK_CHAIN[i]);
            if (strategy == null) continue;
            try {
                return strategy.execute(userMessage, executor, evaluator, maxRounds);
            } catch (Exception e) { continue; }
        }

        return new PlanningStrategy.PlanResult("All strategies failed", 0, false);
    }

    public Map<String, PlanningStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
