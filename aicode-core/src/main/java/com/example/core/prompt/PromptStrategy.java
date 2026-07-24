package com.example.core.prompt;

import java.util.Map;

/**
 * Prompt策略
 */
public class PromptStrategy {

    public enum StrategyType {
        SINGLE, CHAIN, TREE_OF_THOUGHT, REACT, REFLEXION, MULTI_AGENT
    }

    private String id;
    private String name;
    private StrategyType type;

    public PromptStrategy() {}

    public PromptStrategy(String id, String name, StrategyType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public String execute(PromptTemplate template, Map<String, String> context) {
        return switch (type) {
            case SINGLE -> executeSingle(template, context);
            case CHAIN -> executeChain(template, context);
            case REACT -> executeReAct(template, context);
            case REFLEXION -> executeReflexion(template, context);
            case TREE_OF_THOUGHT -> executeTreeOfThought(template, context);
            case MULTI_AGENT -> executeMultiAgent(template, context);
        };
    }

    private String executeSingle(PromptTemplate template, Map<String, String> context) {
        return template.render(context);
    }

    private String executeChain(PromptTemplate template, Map<String, String> context) {
        return template.render(context);
    }

    private String executeReAct(PromptTemplate template, Map<String, String> context) {
        Map<String, String> enriched = new java.util.HashMap<>(context);
        enriched.put("reasoning", "Thought: Analyze the request\nAction: Process\nObservation: Result");
        return template.render(enriched);
    }

    private String executeReflexion(PromptTemplate template, Map<String, String> context) {
        Map<String, String> enriched = new java.util.HashMap<>(context);
        enriched.put("reflection", "Reflect on previous attempt and improve");
        return template.render(enriched);
    }

    private String executeTreeOfThought(PromptTemplate template, Map<String, String> context) {
        return template.render(context);
    }

    private String executeMultiAgent(PromptTemplate template, Map<String, String> context) {
        return template.render(context);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public StrategyType getType() { return type; }
    public void setType(StrategyType type) { this.type = type; }
}
