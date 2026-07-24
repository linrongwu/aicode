package com.example.core.prompt;

import java.util.HashMap;
import java.util.Map;

/**
 * Prompt模板
 */
public class PromptTemplate {

    public enum PromptType {
        SYSTEM, USER, ASSISTANT, CHAIN_OF_THOUGHT, FEW_SHOT, ZERO_SHOT, COT, REACT
    }

    private String id;
    private String name;
    private String template;
    private PromptType type;
    private Map<String, String> defaults = new HashMap<>();

    public PromptTemplate() {}

    public PromptTemplate(String id, String name, String template) {
        this(id, name, template, PromptType.USER);
    }

    public PromptTemplate(String id, String name, String template, PromptType type) {
        this.id = id;
        this.name = name;
        this.template = template;
        this.type = type;
    }

    public PromptTemplate withDefault(String key, String value) {
        this.defaults.put(key, value);
        return this;
    }

    public String render(Map<String, String> vars) {
        Map<String, String> allVars = new HashMap<>(defaults);
        allVars.putAll(vars);

        String rendered = template;
        for (Map.Entry<String, String> entry : allVars.entrySet()) {
            rendered = rendered.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return rendered;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
    public PromptType getType() { return type; }
    public void setType(PromptType type) { this.type = type; }
    public Map<String, String> getDefaults() { return defaults; }
    public void setDefaults(Map<String, String> defaults) { this.defaults = defaults; }
}
