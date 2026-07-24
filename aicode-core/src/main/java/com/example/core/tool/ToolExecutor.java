package com.example.core.tool;

import java.util.Map;

/**
 * 工具执行器
 * 解析 LLM 响应中的工具调用并执行（带安全检查）
 */
public class ToolExecutor {

    private final ToolRegistry registry;
    private final ToolCallParser parser = new ToolCallParser();
    private final SecurityGuard securityGuard;

    public ToolExecutor(ToolRegistry registry) {
        this(registry, new SecurityGuard(System.getProperty("user.dir")));
    }

    public ToolExecutor(ToolRegistry registry, SecurityGuard securityGuard) {
        this.registry = registry;
        this.securityGuard = securityGuard;
    }

    /**
     * 执行响应中的所有工具调用，返回结果摘要
     */
    public String executeToolCalls(String llmResponse) {
        if (!parser.hasToolCalls(llmResponse)) {
            return null;
        }

        StringBuilder results = new StringBuilder();
        for (ToolCallParser.ToolCall call : parser.parse(llmResponse)) {
            Tool tool = registry.get(call.toolName()).orElse(null);
            if (tool == null) {
                results.append("Tool not found: ").append(call.toolName()).append("\n");
                continue;
            }

            // 安全检查
            SecurityGuard.SafetyCheck check = securityGuard.check(call.toolName(), call.arguments());
            if (check.blocked()) {
                results.append(String.format("[%s] BLOCKED: %s\n", call.toolName(), check.message()));
                continue;
            }
            if (check.message() != null) {
                results.append(String.format("[%s] WARNING: %s\n", call.toolName(), check.message()));
            }

            ToolResult result = tool.execute(call.arguments());
            results.append(String.format("[%s] %s\n", call.toolName(), result.toDisplayString()));
        }
        return results.toString();
    }

    public boolean hasToolCalls(String response) {
        return parser.hasToolCalls(response);
    }

    public String stripToolCalls(String response) {
        return parser.stripToolCalls(response);
    }

    public ToolRegistry getRegistry() { return registry; }
    public SecurityGuard getSecurityGuard() { return securityGuard; }
}
