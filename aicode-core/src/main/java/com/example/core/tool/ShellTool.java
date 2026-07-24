package com.example.core.tool;

import java.io.*;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Shell 命令执行工具
 *
 * 安全措施：
 * 1. 内置安全检查（defense in depth）
 * 2. 命令黑名单过滤
 * 3. 可配置超时
 */
public class ShellTool implements Tool {

    private static final long DEFAULT_TIMEOUT_MS = 30_000;
    private static final Pattern DANGEROUS_PATTERN = Pattern.compile(
        "rm\\s+-rf\\s+[/~]|mkfs|dd\\s+if=|chmod\\s+-R\\s+777\\s+/|/dev/sd|"
        + "shutdown|reboot|halt|init\\s+[06]|wget.*\\|\\s*sh|curl.*\\|\\s*sh");

    private static final Set<String> BLOCKED_COMMANDS = Set.of(
        "rm -rf /", "rm -rf /*", "mkfs", ":(){ :|:& };:"
    );

    private final String baseDir;
    private final long timeoutMs;

    public ShellTool(String baseDir) {
        this(baseDir, DEFAULT_TIMEOUT_MS);
    }

    public ShellTool(String baseDir, long timeoutMs) {
        this.baseDir = baseDir;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String getName() { return "shell"; }

    @Override
    public String getDescription() { return "Execute a shell command and return its output"; }

    @Override
    public String getParameterSchema() {
        return "{\"command\": \"string (required)\"}";
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String command = (String) params.get("command");
        if (command == null) return ToolResult.fail("command is required");

        // 内置安全检查（defense in depth）
        ToolResult securityCheck = checkSecurity(command);
        if (securityCheck != null) return securityCheck;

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
                return ToolResult.fail("Command timed out after " + timeoutMs + "ms");
            }

            int exitCode = process.exitValue();
            if (exitCode == 0) {
                return ToolResult.ok(output.isEmpty() ? "(no output)" : output);
            } else {
                return ToolResult.fail("Exit code " + exitCode + ":\n" + output);
            }
        } catch (Exception e) {
            return ToolResult.fail("Execution failed: " + e.getMessage());
        }
    }

    /**
     * 内置安全检查
     */
    private ToolResult checkSecurity(String command) {
        String lower = command.toLowerCase().trim();

        // 黑名单检查
        for (String blocked : BLOCKED_COMMANDS) {
            if (lower.contains(blocked.toLowerCase())) {
                return ToolResult.fail("BLOCKED: Dangerous command detected");
            }
        }

        // 危险模式检查
        if (DANGEROUS_PATTERN.matcher(lower).find()) {
            return ToolResult.fail("BLOCKED: Potentially dangerous command pattern");
        }

        // Shell 元字符检查（防止多命令注入）
        if (command.contains("\n") || command.contains("\r")) {
            return ToolResult.fail("BLOCKED: Newline characters not allowed");
        }

        return null; // 安全
    }
}
