package com.example.core.tool;

import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 代码搜索工具（grep）
 */
public class CodeSearchTool implements Tool {

    private final String baseDir;

    public CodeSearchTool(String baseDir) {
        this.baseDir = baseDir;
    }

    @Override
    public String getName() { return "search_code"; }

    @Override
    public String getDescription() { return "Search for a pattern in code files (regex supported)"; }

    @Override
    public String getParameterSchema() {
        return "{\"pattern\": \"string (required)\", \"file_pattern\": \"string (optional, e.g. *.java)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String pattern = (String) params.get("pattern");
        if (pattern == null) return ToolResult.fail("pattern is required");
        String filePattern = (String) params.getOrDefault("file_pattern", "*.java");

        try {
            Path dir = Path.of(baseDir);
            if (!Files.exists(dir)) return ToolResult.fail("Directory not found: " + baseDir);

            java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);

            try (Stream<Path> files = Files.walk(dir)) {
                String results = files
                    .filter(p -> Files.isRegularFile(p) && matchesGlob(p.getFileName().toString(), filePattern))
                    .flatMap(p -> {
                        try {
                            return Files.lines(p)
                                .map(l -> p.relativize(dir) + ":" + l)
                                .filter(l -> regex.matcher(l).find());
                        } catch (IOException e) {
                            return Stream.empty();
                        }
                    })
                    .limit(100)
                    .collect(Collectors.joining("\n"));

                if (results.isEmpty()) return ToolResult.ok("No matches found for: " + pattern);
                return ToolResult.ok(results);
            }
        } catch (Exception e) {
            return ToolResult.fail("Search failed: " + e.getMessage());
        }
    }

    private boolean matchesGlob(String name, String glob) {
        String regex = glob.replace(".", "\\.").replace("*", ".*");
        return name.matches(regex);
    }
}
