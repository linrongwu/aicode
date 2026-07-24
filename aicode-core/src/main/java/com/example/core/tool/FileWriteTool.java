package com.example.core.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 文件写入工具
 */
public class FileWriteTool implements Tool {

    private final String baseDir;

    public FileWriteTool(String baseDir) {
        this.baseDir = baseDir;
    }

    @Override
    public String getName() { return "write_file"; }

    @Override
    public String getDescription() { return "Write content to a file (creates or overwrites)"; }

    @Override
    public String getParameterSchema() {
        return "{\"file_path\": \"string (required)\", \"content\": \"string (required)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String filePath = (String) params.get("file_path");
        String content = (String) params.get("content");
        if (filePath == null) return ToolResult.fail("file_path is required");
        if (content == null) return ToolResult.fail("content is required");

        try {
            Path path = resolvePath(filePath);
            Files.createDirectories(path.getParent());
            Files.writeString(path, content);
            return ToolResult.ok("Written " + content.length() + " chars to " + filePath);
        } catch (IOException e) {
            return ToolResult.fail("Write failed: " + e.getMessage());
        }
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
