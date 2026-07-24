package com.example.core.tool;

/**
 * 工具执行结果
 */
public record ToolResult(boolean success, String output, String error) {

    public static ToolResult ok(String output) {
        return new ToolResult(true, output, null);
    }

    public static ToolResult fail(String error) {
        return new ToolResult(false, null, error);
    }

    public String toDisplayString() {
        if (success) {
            return output;
        }
        return "ERROR: " + error;
    }
}
