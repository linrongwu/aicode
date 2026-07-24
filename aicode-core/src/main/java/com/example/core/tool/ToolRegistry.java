package com.example.core.tool;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 工具注册表
 */
public class ToolRegistry {

    private final Map<String, Tool> tools = new ConcurrentHashMap<>();

    public void register(Tool tool) {
        tools.put(tool.getName(), tool);
    }

    public Optional<Tool> get(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public List<Tool> getAll() {
        return List.copyOf(tools.values());
    }

    /**
     * 生成工具描述（注入到 Prompt 中让 LLM 知道有哪些工具可用）
     */
    public String buildToolDescriptions() {
        StringBuilder sb = new StringBuilder();
        sb.append("Available tools:\n");
        for (Tool tool : tools.values()) {
            sb.append("- ").append(tool.getName()).append(": ").append(tool.getDescription()).append("\n");
            sb.append("  Parameters: ").append(tool.getParameterSchema()).append("\n");
        }
        return sb.toString();
    }
}
