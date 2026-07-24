package com.example.core.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 文件读取工具
 */
public class FileReadTool implements Tool {

    private final String baseDir;

    public FileReadTool(String baseDir) {
        this.baseDir = baseDir;
    }

    @Override
    public String getName() { return "read_file"; }

    @Override
    public String getDescription() { return "Read the contents of a file"; }

    @Override
    public String getParameterSchema() {
        return "{\"file_path\": \"string (required)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String filePath = (String) params.get("file_path");
        if (filePath == null) return ToolResult.fail("file_path is required");

        try {
            Path path = resolvePath(filePath);
            if (!Files.exists(path)) return ToolResult.fail("File not found: " + filePath);
            if (Files.isDirectory(path)) return ToolResult.fail("Is a directory: " + filePath);

            String content = Files.readString(path);
            long lines = content.lines().count();
            return ToolResult.ok(String.format("File: %s (%d lines)\n%s", filePath, lines, content));
        } catch (IOException e) {
            return ToolResult.fail("Read failed: " + e.getMessage());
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
