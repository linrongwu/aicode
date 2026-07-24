package com.example.core.tool;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Git 操作工具
 */
public class GitTool implements Tool {

    private final String baseDir;
    private final long timeoutMs;

    public GitTool(String baseDir) {
        this(baseDir, 30_000);
    }

    public GitTool(String baseDir, long timeoutMs) {
        this.baseDir = baseDir;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String getName() { return "git"; }

    @Override
    public String getDescription() { return "Execute git commands (status, diff, add, commit, log, branch, checkout)"; }

    @Override
    public String getParameterSchema() {
        return "{\"action\": \"string (status|diff|add|commit|log|branch|checkout)\", " +
               "\"args\": \"string (optional, e.g. commit message, branch name)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String action = (String) params.get("action");
        if (action == null) return ToolResult.fail("action is required");

        String args = (String) params.getOrDefault("args", "");
        args = sanitizeArgs(args);

        String command = switch (action) {
            case "status" -> "git status";
            case "diff" -> "git diff";
            case "log" -> "git log --oneline -20";
            case "branch" -> "git branch";
            case "add" -> "git add " + (args.isEmpty() ? "." : args);
            case "commit" -> "git commit -m " + quoteArgs(args);
            case "checkout" -> "git checkout " + args;
            case "push" -> "git push " + args;
            case "pull" -> "git pull " + args;
            default -> null;
        };

        if (command == null) {
            return ToolResult.fail("Unknown git action: " + action);
        }

        return executeCommand(command);
    }

    /**
     * 清理参数中的危险字符
     */
    private String sanitizeArgs(String args) {
        if (args == null) return "";
        // 移除 shell 元字符、换行符、百分号，防止命令注入
        return args.replaceAll("[;|&`$(){}\\[\\]<>!\\n\\r\\t%]", "").trim();
    }

    /**
     * 安全地引用参数（用于 commit message）
     */
    private String quoteArgs(String args) {
        if (args.isEmpty()) return "\"\"";
        // 转义双引号和反斜杠
        String escaped = args.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + escaped + "\"";
    }

    private ToolResult executeCommand(String command) {
        try {
            boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
            String[] cmd = isWindows
                ? new String[]{"cmd", "/c", command}
                : new String[]{"sh", "-c", command};

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(new java.io.File(baseDir));
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                output = sb.toString();
            }

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return ToolResult.fail("Git command timed out");
            }

            int exitCode = process.exitValue();
            if (exitCode == 0) {
                return ToolResult.ok(output.isEmpty() ? "(no output)" : output);
            } else {
                return ToolResult.fail("Git error (exit " + exitCode + "):\n" + output);
            }
        } catch (Exception e) {
            return ToolResult.fail("Git execution failed: " + e.getMessage());
        }
    }
}
