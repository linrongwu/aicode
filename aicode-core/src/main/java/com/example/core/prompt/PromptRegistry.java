package com.example.core.prompt;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prompt注册表
 */
public class PromptRegistry {

    private final Map<String, PromptTemplate> templates = new ConcurrentHashMap<>();
    private final Map<String, PromptStrategy> strategies = new ConcurrentHashMap<>();

    public void registerTemplate(PromptTemplate template) {
        templates.put(template.getId(), template);
    }

    public void registerStrategy(PromptStrategy strategy) {
        strategies.put(strategy.getId(), strategy);
    }

    public Optional<PromptTemplate> getTemplate(String id) {
        return Optional.ofNullable(templates.get(id));
    }

    public Optional<PromptStrategy> getStrategy(String id) {
        return Optional.ofNullable(strategies.get(id));
    }

    public Map<String, PromptTemplate> getAllTemplates() {
        return Map.copyOf(templates);
    }

    public Map<String, PromptStrategy> getAllStrategies() {
        return Map.copyOf(strategies);
    }
}
