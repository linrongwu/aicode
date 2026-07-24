package com.example.core.context.strategy;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Embedding 策略管理器
 *
 * 降级链：当前策略 → N-gram → 默认
 */
public class EmbeddingStrategyManager {

    private final Map<String, EmbeddingStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "ngram";

    private static final String[] FALLBACK_CHAIN = {"ngram"};

    public EmbeddingStrategyManager(EmbeddingStrategy primaryStrategy) {
        registerStrategy(primaryStrategy);
        registerStrategy(new NgramEmbeddingStrategy());
    }

    public void registerStrategy(EmbeddingStrategy strategy) {
        strategies.put(strategy.getName(), strategy);
    }

    public void setCurrentStrategy(String name) {
        if (strategies.containsKey(name)) this.currentStrategy = name;
    }

    public String getCurrentStrategy() { return currentStrategy; }

    public List<Float> embed(String text) {
        return getStrategy().embed(text);
    }

    public float cosineSimilarity(List<Float> vec1, List<Float> vec2) {
        return getStrategy().cosineSimilarity(vec1, vec2);
    }

    public int getDimension() {
        return getStrategy().getDimension();
    }

    private EmbeddingStrategy getStrategy() {
        EmbeddingStrategy current = strategies.get(currentStrategy);
        if (current != null) return current;
        for (String name : FALLBACK_CHAIN) {
            EmbeddingStrategy s = strategies.get(name);
            if (s != null) return s;
        }
        return strategies.values().iterator().next();
    }

    public Map<String, EmbeddingStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
