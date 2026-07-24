package com.example.core.tool;

import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 安全守卫
 * 在工具执行前检查操作是否安全
 */
public class SecurityGuard {

    private static final Set<String> BLOCKED_COMMANDS = Set.of(
        "rm -rf /", "rm -rf /*", "mkfs", ":(){ :|:& };:",
        "chmod -R 777 /", "shutdown", "reboot", "halt",
        "init 0", "init 6", "> /dev/sda", "wget", "curl|sh"
    );

    private static final Pattern DANGEROUS_PATTERN = Pattern.compile(
        "rm\\s+-rf\\s+[/~]|:\\(\\)\\s*\\{|mkfs|dd\\s+if=|chmod\\s+-R\\s+777\\s+/|/dev/sd"
        + "|shutdown|reboot|halt|init\\s+[06]|curl.*\\|\\s*sh");

    private final String allowedBaseDir;

    public SecurityGuard(String allowedBaseDir) {
        this.allowedBaseDir = allowedBaseDir;
    }

    public SafetyCheck check(String toolName, java.util.Map<String, Object> params) {
        return switch (toolName) {
            case "shell" -> checkShell((String) params.get("command"));
            case "write_file", "edit_file" -> checkFileWrite((String) params.get("file_path"));
            case "read_file" -> checkFileRead((String) params.get("file_path"));
            case "git" -> checkGit((String) params.get("action"), (String) params.get("args"));
            default -> SafetyCheck.ok();
        };
    }

    private SafetyCheck checkShell(String command) {
        if (command == null) return SafetyCheck.ok();

        String lower = command.toLowerCase().trim();

        for (String blocked : BLOCKED_COMMANDS) {
            if (lower.contains(blocked.toLowerCase())) {
                return SafetyCheck.blocked("Dangerous command detected: " + blocked);
            }
        }

        if (DANGEROUS_PATTERN.matcher(lower).find()) {
            return SafetyCheck.blocked("Potentially dangerous command pattern detected");
        }

        // 检查换行符（防止多命令注入）
        if (command.contains("\n") || command.contains("\r")) {
            return SafetyCheck.blocked("Newline characters not allowed in commands");
        }

        return SafetyCheck.ok();
    }

    private SafetyCheck checkFileWrite(String filePath) {
        if (filePath == null) return SafetyCheck.ok();

        // 路径包含检查：确保在 baseDir 内
        Path resolved = Path.of(allowedBaseDir).resolve(filePath).normalize();
        Path base = Path.of(allowedBaseDir).toAbsolutePath().normalize();
        if (!resolved.startsWith(base)) {
            return SafetyCheck.blocked("Path traversal detected: " + filePath);
        }

        // 敏感文件检查
        String lower = resolved.toString().toLowerCase();
        if (lower.contains("/etc/passwd") || lower.contains("/etc/shadow") ||
            lower.contains("/etc/hosts") || lower.contains("/proc/") ||
            lower.contains("/sys/")) {
            return SafetyCheck.blocked("Cannot write to system file: " + filePath);
        }

        return SafetyCheck.ok();
    }

    private SafetyCheck checkFileRead(String filePath) {
        if (filePath == null) return SafetyCheck.ok();

        // 路径包含检查
        Path resolved = Path.of(allowedBaseDir).resolve(filePath).normalize();
        Path base = Path.of(allowedBaseDir).toAbsolutePath().normalize();
        if (!resolved.startsWith(base)) {
            return SafetyCheck.warn("Path traversal detected: " + filePath);
        }

        return SafetyCheck.ok();
    }

    private SafetyCheck checkGit(String action, String args) {
        if ("push".equals(action) && args != null && args.contains("--force")) {
            return SafetyCheck.blocked("Force push is not allowed");
        }
        return SafetyCheck.ok();
    }

    public record SafetyCheck(boolean safe, boolean blocked, String message) {
        public static SafetyCheck ok() {
            return new SafetyCheck(true, false, null);
        }

        public static SafetyCheck warn(String message) {
            return new SafetyCheck(true, false, message);
        }

        public static SafetyCheck blocked(String message) {
            return new SafetyCheck(false, true, message);
        }
    }
}
