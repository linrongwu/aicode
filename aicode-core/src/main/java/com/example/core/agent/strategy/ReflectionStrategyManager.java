package com.example.core.agent.strategy;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 反思策略管理器
 *
 * 管理多种反思策略，支持运行时切换和自动降级。
 *
 * 降级链：
 *   LLM 评估 → 启发式评估 → 直接通过
 */
public class ReflectionStrategyManager {

    private final Map<String, ReflectionStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "llm";

    // 降级链：当前策略失败时依次尝试
    private static final String[] FALLBACK_CHAIN = {"llm", "heuristic", "none"};

    public ReflectionStrategyManager(ReflectionStrategy primaryStrategy) {
        registerStrategy(primaryStrategy);
        registerStrategy(new HeuristicReflectionStrategy());
        registerStrategy(new NoReflectionStrategy());
    }

    public void registerStrategy(ReflectionStrategy strategy) {
        strategies.put(strategy.getName(), strategy);
    }

    public void setCurrentStrategy(String name) {
        if (strategies.containsKey(name)) {
            this.currentStrategy = name;
        }
    }

    public String getCurrentStrategy() {
        return currentStrategy;
    }

    /**
     * 执行评估（带自动降级）
     */
    public ReflectionStrategy.EvaluationResult evaluate(String userRequest, String response, String model) {
        // 从当前策略开始，沿降级链尝试
        int startIdx = 0;
        for (int i = 0; i < FALLBACK_CHAIN.length; i++) {
            if (FALLBACK_CHAIN[i].equals(currentStrategy)) {
                startIdx = i;
                break;
            }
        }

        for (int i = startIdx; i < FALLBACK_CHAIN.length; i++) {
            ReflectionStrategy strategy = strategies.get(FALLBACK_CHAIN[i]);
            if (strategy == null) continue;

            try {
                ReflectionStrategy.EvaluationResult result = strategy.evaluate(userRequest, response, model);
                // 如果评估成功（没有抛异常），返回结果
                return result;
            } catch (Exception e) {
                // 当前策略失败，继续尝试下一个
                continue;
            }
        }

        // 所有策略都失败（不应该发生，因为 NoReflectionStrategy 总是成功）
        return new ReflectionStrategy.EvaluationResult(0.5, false, null);
    }

    public Map<String, ReflectionStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
