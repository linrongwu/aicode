package com.example.core.prompt;

import java.util.Map;
import java.util.Optional;

/**
 * Prompt管理器
 * 管理所有Prompt模板和策略
 */
public class PromptManager {

    private final PromptRegistry registry;

    public PromptManager(PromptRegistry registry) {
        this.registry = registry;
        initDefaultTemplates();
        initDefaultStrategies();
    }

    public Optional<PromptTemplate> getTemplate(String id) {
        return registry.getTemplate(id);
    }

    public void registerTemplate(PromptTemplate template) {
        registry.registerTemplate(template);
    }

    public String buildPrompt(String templateId, String strategyId, Map<String, String> context) {
        PromptTemplate template = registry.getTemplate(templateId)
            .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));

        PromptStrategy strategy = registry.getStrategy(strategyId)
            .orElseGet(() -> registry.getStrategy("single").orElse(null));

        if (strategy == null) {
            return template.render(context);
        }

        return strategy.execute(template, context);
    }

    private void initDefaultTemplates() {
        registry.registerTemplate(new PromptTemplate(
            "system_base",
            "Base System Prompt",
            "You are an AI coding assistant. Help users with programming tasks.\n\n" +
            "Context:\n{{context}}\n\n" +
            "Available tools:\n{{tools}}\n\n" +
            "{{tool_usage_hint}}",
            PromptTemplate.PromptType.SYSTEM
        ));

        registry.registerTemplate(new PromptTemplate(
            "code_generation",
            "Code Generation",
            "Generate the following code:\n{{input}}\n\nRequirements:\n" +
            "1. Follow Java naming conventions\n" +
            "2. Include appropriate comments\n" +
            "3. Use best practices\n" +
            "4. Handle possible exceptions",
            PromptTemplate.PromptType.USER
        ));

        registry.registerTemplate(new PromptTemplate(
            "code_review",
            "Code Review",
            "Review the following code for quality and suggest improvements:\n{{code}}",
            PromptTemplate.PromptType.USER
        ));

        registry.registerTemplate(new PromptTemplate(
            "code_debug",
            "Code Debug",
            "Analyze the following code and identify issues:\nCode: {{code}}\nIssue: {{issue}}\n\n" +
            "Provide:\n1. Problem location\n2. Fix\n3. Fixed code",
            PromptTemplate.PromptType.USER
        ));
    }

    private void initDefaultStrategies() {
        registry.registerStrategy(new PromptStrategy("single", "Single Prompt", PromptStrategy.StrategyType.SINGLE));
        registry.registerStrategy(new PromptStrategy("chain", "Chain Prompt", PromptStrategy.StrategyType.CHAIN));
        registry.registerStrategy(new PromptStrategy("react", "ReAct", PromptStrategy.StrategyType.REACT));
        registry.registerStrategy(new PromptStrategy("reflexion", "Reflexion", PromptStrategy.StrategyType.REFLEXION));
    }
}
