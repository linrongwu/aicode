package com.example.core.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;
import java.util.regex.*;

/**
 * 从 LLM 响应中解析工具调用
 *
 * 支持两种格式：
 *
 * 1. 自定义 XML 格式（默认）：
 *    <tool name="read_file" arguments={"file_path": "src/Main.java"} />
 *
 * 2. 标准 function-calling 格式（OpenAI 兼容）：
 *    ```json
 *    {"tool_calls": [{"function": {"name": "read_file", "arguments": "{\"file_path\":\"src/Main.java\"}"}}]}
 *    ```
 */
public class ToolCallParser {

    // 自定义 XML 格式
    private static final Pattern XML_TOOL_PATTERN = Pattern.compile(
        "<tool\\s+name=\"([^\"]+)\"\\s+arguments=\\{([^}]*)\\}\\s*/>",
        Pattern.DOTALL
    );

    // 标准 JSON function-calling 格式（在 markdown code block 中）
    private static final Pattern JSON_TOOL_PATTERN = Pattern.compile(
        "```(?:json)?\\s*\\n(\\{[\\s\\S]*\"tool_calls\"[\\s\\S]*\\})\\s*\\n```",
        Pattern.DOTALL
    );

    // 也支持不在 code block 中的 JSON
    private static final Pattern JSON_TOOL_PATTERN_PLAIN = Pattern.compile(
        "\\{\"tool_calls\"\\s*:\\s*\\[([\\s\\S]*?)\\]\\s*\\}",
        Pattern.DOTALL
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 解析响应中的所有工具调用
     */
    public List<ToolCall> parse(String response) {
        List<ToolCall> calls = new ArrayList<>();

        // 尝试解析 XML 格式
        calls.addAll(parseXmlFormat(response));

        // 尝试解析 JSON 格式
        calls.addAll(parseJsonFormat(response));

        return calls;
    }

    /**
     * 响应中是否包含工具调用
     */
    public boolean hasToolCalls(String response) {
        if (XML_TOOL_PATTERN.matcher(response).find()) return true;
        if (JSON_TOOL_PATTERN.matcher(response).find()) return true;
        return JSON_TOOL_PATTERN_PLAIN.matcher(response).find();
    }

    /**
     * 去掉工具调用标签/块，只保留文本部分
     */
    public String stripToolCalls(String response) {
        String result = XML_TOOL_PATTERN.matcher(response).replaceAll("");
        result = JSON_TOOL_PATTERN.matcher(result).replaceAll("");
        result = JSON_TOOL_PATTERN_PLAIN.matcher(result).replaceAll("");
        return result.trim();
    }

    private List<ToolCall> parseXmlFormat(String response) {
        List<ToolCall> calls = new ArrayList<>();
        Matcher matcher = XML_TOOL_PATTERN.matcher(response);
        while (matcher.find()) {
            String toolName = matcher.group(1);
            String argsJson = matcher.group(2);
            Map<String, Object> args = parseSimpleJson(argsJson);
            calls.add(new ToolCall(toolName, args));
        }
        return calls;
    }

    private List<ToolCall> parseJsonFormat(String response) {
        List<ToolCall> calls = new ArrayList<>();

        // 先尝试 code block 中的 JSON
        Matcher matcher = JSON_TOOL_PATTERN.matcher(response);
        if (!matcher.find()) {
            // 再尝试普通 JSON
            matcher = JSON_TOOL_PATTERN_PLAIN.matcher(response);
        }
        if (!matcher.find()) return calls;

        try {
            String jsonStr = matcher.group(1);
            // 补全外层括号（如果是 plain 匹配可能不完整）
            if (!jsonStr.trim().startsWith("{")) {
                jsonStr = "{" + jsonStr + "}";
            }

            JsonNode root = objectMapper.readTree(jsonStr);
            JsonNode toolCalls = root.get("tool_calls");
            if (toolCalls != null && toolCalls.isArray()) {
                for (JsonNode tc : toolCalls) {
                    JsonNode function = tc.get("function");
                    if (function != null) {
                        String name = function.get("name").asText();
                        String argsStr = function.has("arguments") ? function.get("arguments").asText("{}") : "{}";
                        Map<String, Object> args = parseSimpleJson(argsStr);
                        calls.add(new ToolCall(name, args));
                    }
                }
            }
        } catch (Exception e) {
            // JSON 解析失败，忽略
        }

        return calls;
    }

    /**
     * 解析简单的 key-value JSON
     */
    private Map<String, Object> parseSimpleJson(String json) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (json == null || json.isBlank()) return map;

        // 尝试 Jackson 解析
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node.isObject()) {
                var fields = node.fields();
                while (fields.hasNext()) {
                    var entry = fields.next();
                    map.put(entry.getKey(), entry.getValue().asText());
                }
                return map;
            }
        } catch (Exception e) {
            // 降级到正则解析
        }

        // 正则降级
        Pattern kvPattern = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"?([^\"},]+)\"?");
        Matcher m = kvPattern.matcher(json);
        while (m.find()) {
            String key = m.group(1);
            String value = m.group(2).trim();
            if (value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1);
            }
            map.put(key, value);
        }
        return map;
    }

    public record ToolCall(String toolName, Map<String, Object> arguments) {}
}
