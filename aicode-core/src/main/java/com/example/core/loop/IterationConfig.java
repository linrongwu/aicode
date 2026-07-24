package com.example.core.loop;

import java.util.Map;

/**
 * 迭代配置
 */
public class IterationConfig {

    private Map<String, Object> parameters;

    public IterationConfig() {}

    public IterationConfig(Map<String, Object> parameters) {
        this.parameters = parameters;
    }

    public Map<String, Object> getParameters() { return parameters; }
    public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
}
