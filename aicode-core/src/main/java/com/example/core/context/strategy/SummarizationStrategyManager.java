package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 摘要策略管理器
 *
 * 管理多种摘要策略，支持运行时切换和自动降级。
 *
 * 降级链：
 *   LLM 摘要 → 提取式摘要 → 无摘要（直接裁剪）
 */
public class SummarizationStrategyManager {

    private final Map<String, SummarizationStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "llm";

    private static final String[] FALLBACK_CHAIN = {"llm", "extractive", "none"};

    public SummarizationStrategyManager(SummarizationStrategy primaryStrategy) {
        registerStrategy(primaryStrategy);
        registerStrategy(new ExtractiveSummarizationStrategy());
        registerStrategy(new NoSummarizationStrategy());
    }

    public void registerStrategy(SummarizationStrategy strategy) {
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
     * 执行摘要（带自动降级）
     */
    public SummarizationStrategy.SummaryResult summarize(List<ChatMessage> messages, int keepRecent, String model) {
        int startIdx = 0;
        for (int i = 0; i < FALLBACK_CHAIN.length; i++) {
            if (FALLBACK_CHAIN[i].equals(currentStrategy)) {
                startIdx = i;
                break;
            }
        }

        for (int i = startIdx; i < FALLBACK_CHAIN.length; i++) {
            SummarizationStrategy strategy = strategies.get(FALLBACK_CHAIN[i]);
            if (strategy == null) continue;

            try {
                SummarizationStrategy.SummaryResult result = strategy.summarize(messages, keepRecent, model);
                return result;
            } catch (Exception e) {
                continue;
            }
        }

        return new SummarizationStrategy.SummaryResult(null, 0);
    }

    public Map<String, SummarizationStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
