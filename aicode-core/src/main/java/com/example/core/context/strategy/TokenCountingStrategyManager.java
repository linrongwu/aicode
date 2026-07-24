package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 计数策略管理器
 *
 * 降级链：code-aware → character
 */
public class TokenCountingStrategyManager {

    private final Map<String, TokenCountingStrategy> strategies = new ConcurrentHashMap<>();
    private String currentStrategy = "character";

    private static final String[] FALLBACK_CHAIN = {"code-aware", "character"};

    public TokenCountingStrategyManager(TokenCountingStrategy primaryStrategy) {
        registerStrategy(primaryStrategy);
        registerStrategy(new CharacterTokenCountingStrategy());
        registerStrategy(new CodeAwareTokenCountingStrategy());
    }

    public void registerStrategy(TokenCountingStrategy strategy) {
        strategies.put(strategy.getName(), strategy);
    }

    public void setCurrentStrategy(String name) {
        if (strategies.containsKey(name)) this.currentStrategy = name;
    }

    public String getCurrentStrategy() { return currentStrategy; }

    public int countTokens(String text) {
        return getStrategy().countTokens(text);
    }

    public int countMessages(List<ChatMessage> messages) {
        return getStrategy().countMessages(messages);
    }

    private TokenCountingStrategy getStrategy() {
        for (String name : FALLBACK_CHAIN) {
            TokenCountingStrategy s = strategies.get(name);
            if (s != null && name.equals(currentStrategy)) return s;
        }
        // 降级到 character
        TokenCountingStrategy fallback = strategies.get("character");
        return fallback != null ? fallback : strategies.values().iterator().next();
    }

    public Map<String, TokenCountingStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
