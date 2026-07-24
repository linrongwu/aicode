package com.example.core.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 精确编辑工具
 * 在文件中查找并替换指定内容
 */
public class EditTool implements Tool {

    private final String baseDir;

    public EditTool(String baseDir) {
        this.baseDir = baseDir;
    }

    @Override
    public String getName() { return "edit_file"; }

    @Override
    public String getDescription() { return "Edit a file by finding and replacing a specific string"; }

    @Override
    public String getParameterSchema() {
        return "{\"file_path\": \"string (required)\", " +
               "\"old_string\": \"string (required, exact text to find)\", " +
               "\"new_string\": \"string (required, replacement text)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String filePath = (String) params.get("file_path");
        String oldString = (String) params.get("old_string");
        String newString = (String) params.get("new_string");

        if (filePath == null) return ToolResult.fail("file_path is required");
        if (oldString == null) return ToolResult.fail("old_string is required");
        if (newString == null) return ToolResult.fail("new_string is required");

        try {
            Path path = resolvePath(filePath);
            if (!Files.exists(path)) return ToolResult.fail("File not found: " + filePath);

            String content = Files.readString(path);

            // 检查 oldString 是否存在
            int count = countOccurrences(content, oldString);
            if (count == 0) {
                return ToolResult.fail("old_string not found in " + filePath);
            }
            if (count > 1) {
                return ToolResult.fail("old_string found " + count + " times in " + filePath +
                    ". Please provide more context to make it unique.");
            }

            // 执行替换
            String newContent = content.replace(oldString, newString);
            Files.writeString(path, newContent);

            return ToolResult.ok(String.format("Edited %s (replaced %d occurrence)", filePath, count));
        } catch (IOException e) {
            return ToolResult.fail("Edit failed: " + e.getMessage());
        }
    }

    private int countOccurrences(String text, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    private Path resolvePath(String filePath) {
        Path resolved = Path.of(baseDir).resolve(filePath).normalize();
        Path base = Path.of(baseDir).toAbsolutePath().normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("Path traversal detected: " + filePath);
        }
        return resolved;
    }
}
