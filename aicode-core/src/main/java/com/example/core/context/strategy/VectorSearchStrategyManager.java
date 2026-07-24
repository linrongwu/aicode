package com.example.core.context.strategy;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 向量搜索策略管理器
 *
 * 降级链：bucket → brute-force
 */
public class VectorSearchStrategyManager {

    private final Map<String, VectorSearchStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "bucket";

    private static final String[] FALLBACK_CHAIN = {"bucket", "brute-force"};

    public VectorSearchStrategyManager() {
        registerStrategy(new BucketSearchStrategy());
        registerStrategy(new BruteForceSearchStrategy());
    }

    public void registerStrategy(VectorSearchStrategy strategy) {
        strategies.put(strategy.getName(), strategy);
    }

    public void setCurrentStrategy(String name) {
        if (strategies.containsKey(name)) this.currentStrategy = name;
    }

    public String getCurrentStrategy() { return currentStrategy; }

    public List<VectorSearchStrategy.SearchHit> search(float[] query, List<float[]> vectors, int topK) {
        VectorSearchStrategy strategy = strategies.get(currentStrategy);
        if (strategy == null) strategy = strategies.get("brute-force");
        return strategy.search(query, vectors, topK);
    }

    public Map<String, VectorSearchStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
