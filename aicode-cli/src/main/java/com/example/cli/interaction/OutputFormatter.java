package com.example.cli.interaction;

/**
 * 输出格式化器
 * 负责格式化和展示响应内容
 */
public class OutputFormatter {

    /**
     * 格式化帮助信息
     */
    public String formatHelp() {
        return """
                Available Commands:
                ─────────────────────────────────────────
                /help                  显示帮助信息
                /clear                 清空屏幕
                /status                显示当前状态
                /exit                  退出程序
                
                会话管理:
                /list                  列出所有会话
                /new <name>            创建新会话
                /switch <id>           切换会话
                
                模型管理:
                /models                列出可用模型
                /model <id>            切换模型

                API Key管理:
                /key list              查看Key配置状态
                /key set <provider> <key>  配置API Key
                /key remove <provider> 移除API Key

                Skill管理:
                /skill list            列出所有Skill
                /skill info <id>       查看Skill详情
                /skill run <id>        执行Skill
                ─────────────────────────────────────────
                输入普通文本即可与AI对话
                """;
    }

    /**
     * 格式化状态信息
     */
    public String formatStatus(String sessionName, String modelName) {
        return String.format("""
                ┌─────────────────────────────────────┐
                │           Current Status             │
                ├─────────────────────────────────────┤
                │  Session: %-25s │
                │  Model:   %-25s │
                └─────────────────────────────────────┘
                """, sessionName, modelName);
    }

    /**
     * 格式化会话列表
     */
    public String formatSessionList(java.util.List<String> sessions, String currentSession) {
        StringBuilder sb = new StringBuilder();
        sb.append("Sessions:\n");
        sb.append("─────────────────────────────────────\n");

        if (sessions.isEmpty()) {
            sb.append("  No sessions available.\n");
        } else {
            for (String session : sessions) {
                String marker = session.equals(currentSession) ? " * " : "   ";
                sb.append(String.format("  %s%s\n", marker, session));
            }
        }

        sb.append("─────────────────────────────────────\n");
        return sb.toString();
    }

    /**
     * 格式化模型列表
     */
    public String formatModelList(java.util.List<String> models, String currentModel) {
        StringBuilder sb = new StringBuilder();
        sb.append("Available Models:\n");
        sb.append("─────────────────────────────────────\n");

        if (models.isEmpty()) {
            sb.append("  No models available.\n");
        } else {
            for (String model : models) {
                String marker = model.equals(currentModel) ? " * " : "   ";
                sb.append(String.format("  %s%s\n", marker, model));
            }
        }

        sb.append("─────────────────────────────────────\n");
        return sb.toString();
    }

    /**
     * 格式化成功消息
     */
    public String formatSuccess(String message) {
        return "✓ " + message;
    }

    /**
     * 格式化错误消息
     */
    public String formatError(String message) {
        return "✗ Error: " + message;
    }

    /**
     * 格式化AI响应
     */
    public String formatAIResponse(String response) {
        return "\n" + "─".repeat(50) + "\n" +
               response + "\n" +
               "─".repeat(50) + "\n";
    }
}
