package com.example.cli.interaction;

import com.example.core.context.ContextManager;
import com.example.core.harness.HarnessOrchestrator;
import com.example.core.prompt.PromptManager;
import com.example.management.memory.MemoryManager;
import com.example.management.model.Message;
import com.example.management.model.ModelInfo;
import com.example.management.model.ModelManager;
import com.example.management.model.Role;
import com.example.management.session.SessionManager;
import com.example.management.skill.Skill;
import com.example.management.skill.SkillManager;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 命令处理器
 * 负责执行各种CLI命令，关联管理模块
 */
public class CommandProcessor {

    private final UserInputParser inputParser;
    private final OutputFormatter outputFormatter;

    // 核心模块
    private final PromptManager promptManager;
    private final ContextManager contextManager;
    private final HarnessOrchestrator harnessOrchestrator;

    // 管理模块
    private final SessionManager sessionManager;
    private final ModelManager modelManager;
    private final MemoryManager memoryManager;
    private final SkillManager skillManager;

    public CommandProcessor(
            UserInputParser inputParser,
            OutputFormatter outputFormatter,
            PromptManager promptManager,
            ContextManager contextManager,
            HarnessOrchestrator harnessOrchestrator,
            SessionManager sessionManager,
            ModelManager modelManager,
            MemoryManager memoryManager,
            SkillManager skillManager) {
        this.inputParser = inputParser;
        this.outputFormatter = outputFormatter;
        this.promptManager = promptManager;
        this.contextManager = contextManager;
        this.harnessOrchestrator = harnessOrchestrator;
        this.sessionManager = sessionManager;
        this.modelManager = modelManager;
        this.memoryManager = memoryManager;
        this.skillManager = skillManager;
    }

    /**
     * 处理用户输入（流式版本）
     */
    public String processCommandStreaming(String input, java.util.function.Consumer<String> onToken) {
        ParsedCommand command = inputParser.parseInput(input);
        if (command.getType() == CommandType.MESSAGE) {
            return handleMessage(command, onToken);
        }
        return processCommand(input);
    }

    /**
     * 处理用户输入
     */
    public String processCommand(String input) {
        ParsedCommand command = inputParser.parseInput(input);

        return switch (command.getType()) {
            case HELP -> handleHelp();
            case CLEAR -> handleClear();
            case STATUS -> handleStatus();
            case LIST -> handleList();
            case NEW -> handleNew(command);
            case SWITCH -> handleSwitch(command);
            case DELETE -> handleDelete(command);
            case MODELS -> handleModels();
            case MODEL -> handleModel(command);
            case SKILL -> handleSkill(command);
            case KEY -> handleKey(command);
            case MESSAGE -> handleMessage(command);
            case EXIT -> handleExit();
            case NONE -> "";
            case UNKNOWN -> outputFormatter.formatError("Unknown command. Type /help for available commands.");
        };
    }

    private String handleHelp() {
        return outputFormatter.formatHelp();
    }

    private String handleClear() {
        return "\033[2J\033[H";
    }

    private String handleStatus() {
        com.example.management.model.Session currentSession = sessionManager.getCurrentSession();
        ModelInfo currentModel = modelManager.getCurrentModel();

        String sessionName = currentSession != null ? currentSession.getName() : "None";
        String modelName = currentModel != null ? currentModel.getModelName() : "None";

        return outputFormatter.formatStatus(sessionName, modelName);
    }

    private String handleList() {
        List<com.example.management.model.Session> sessions = sessionManager.getAllSessions();
        List<String> sessionNames = sessions.stream()
            .map(com.example.management.model.Session::getName)
            .collect(Collectors.toList());

        com.example.management.model.Session currentSession = sessionManager.getCurrentSession();
        String currentName = currentSession != null ? currentSession.getName() : null;

        return outputFormatter.formatSessionList(sessionNames, currentName);
    }

    private String handleNew(ParsedCommand command) {
        String name = command.getTarget();
        if (name == null || name.isEmpty()) {
            return outputFormatter.formatError("Usage: /new <session-name>");
        }

        com.example.management.model.Session session = sessionManager.createSession(name);
        return outputFormatter.formatSuccess("Created and switched to session: " + session.getName());
    }

    private String handleSwitch(ParsedCommand command) {
        String target = command.getTarget();
        if (target == null || target.isEmpty()) {
            return outputFormatter.formatError("Usage: /switch <session-name>");
        }

        // 通过名称查找会话
        List<com.example.management.model.Session> sessions = sessionManager.getAllSessions();
        Optional<com.example.management.model.Session> sessionOpt = sessions.stream()
            .filter(s -> s.getName().equals(target))
            .findFirst();

        if (sessionOpt.isEmpty()) {
            return outputFormatter.formatError("Session not found: " + target);
        }

        sessionManager.switchSession(sessionOpt.get().getSessionId());
        return outputFormatter.formatSuccess("Switched to session: " + target);
    }

    private String handleDelete(ParsedCommand command) {
        String target = command.getTarget();
        if (target == null || target.isEmpty()) {
            return outputFormatter.formatError("Usage: /delete <session-name>");
        }

        // 通过名称查找会话
        List<com.example.management.model.Session> sessions = sessionManager.getAllSessions();
        Optional<com.example.management.model.Session> sessionOpt = sessions.stream()
            .filter(s -> s.getName().equals(target))
            .findFirst();

        if (sessionOpt.isEmpty()) {
            return outputFormatter.formatError("Session not found: " + target);
        }

        sessionManager.deleteSession(sessionOpt.get().getSessionId());
        return outputFormatter.formatSuccess("Deleted session: " + target);
    }

    private String handleModels() {
        List<ModelInfo> models = modelManager.listModels();
        ModelInfo currentModel = modelManager.getCurrentModel();

        List<String> modelNames = models.stream()
            .map(ModelInfo::getModelId)
            .collect(Collectors.toList());

        String currentModelId = currentModel != null ? currentModel.getModelId() : null;

        return outputFormatter.formatModelList(modelNames, currentModelId);
    }

    private String handleModel(ParsedCommand command) {
        String target = command.getTarget();
        if (target == null || target.isEmpty()) {
            return outputFormatter.formatError("Usage: /model <model-id>");
        }

        try {
            modelManager.switchModel(target);
            // 同步更新 HarnessOrchestrator 使用的模型
            harnessOrchestrator.setCurrentModel(target);
            return outputFormatter.formatSuccess("Switched to model: " + target);
        } catch (IllegalArgumentException e) {
            return outputFormatter.formatError("Model not found: " + target);
        }
    }

    private String handleSkill(ParsedCommand command) {
        String args = command.getArg("content", "");
        String[] parts = args.split("\\s+", 2);
        String action = parts.length > 0 ? parts[0] : "list";

        return switch (action) {
            case "list" -> handleSkillList();
            case "info" -> parts.length > 1 ? handleSkillInfo(parts[1]) : outputFormatter.formatError("Usage: /skill info <skill-id>");
            case "run" -> parts.length > 1 ? handleSkillRun(parts[1]) : outputFormatter.formatError("Usage: /skill run <skill-id>");
            default -> outputFormatter.formatError("Unknown skill command: " + action);
        };
    }

    private String handleSkillList() {
        List<Skill> skills = skillManager.getAllSkills();

        StringBuilder sb = new StringBuilder();
        sb.append("Available Skills:\n");
        sb.append("──────────────────────────────────────\n");

        for (Skill skill : skills) {
            sb.append(String.format("  %-20s %s\n", skill.getId(), skill.getName()));
        }

        sb.append("──────────────────────────────────────\n");
        return sb.toString();
    }

    private String handleSkillInfo(String skillId) {
        Optional<Skill> skillOpt = skillManager.getSkill(skillId);

        if (skillOpt.isEmpty()) {
            return outputFormatter.formatError("Skill not found: " + skillId);
        }

        Skill skill = skillOpt.get();
        return String.format("""
            Skill: %s
            Name: %s
            Description: %s
            Category: %s
            Type: %s
            Enabled: %s
            """,
            skill.getId(),
            skill.getName(),
            skill.getDescription(),
            skill.getCategory(),
            skill.getType(),
            skill.isEnabled() ? "Yes" : "No"
        );
    }

    private String handleSkillRun(String skillId) {
        try {
            String result = skillManager.executeSkill(skillId, Map.of());
            return outputFormatter.formatSuccess(result);
        } catch (IllegalArgumentException e) {
            return outputFormatter.formatError("Skill not found: " + skillId);
        } catch (IllegalStateException e) {
            return outputFormatter.formatError("Skill is disabled: " + skillId);
        }
    }

    private String handleKey(ParsedCommand command) {
        String args = command.getArg("content", "");
        String[] parts = args.split("\\s+", 2);

        return switch (parts.length > 0 ? parts[0] : "list") {
            case "list" -> handleKeyList();
            case "set" -> parts.length > 1 ? handleKeySet(parts[1]) : "Usage: /key set <provider> <api-key>";
            case "remove" -> parts.length > 1 ? handleKeyRemove(parts[1]) : "Usage: /key remove <provider>";
            default -> "Usage: /key list | /key set <provider> <key> | /key remove <provider>";
        };
    }

    private String handleKeyList() {
        var keyStore = harnessOrchestrator.getLlmClientFactory().getApiKeyStore();
        var registry = harnessOrchestrator.getLlmClientFactory().getModelRegistry();

        StringBuilder sb = new StringBuilder();
        sb.append("API Key Status:\n");
        sb.append("──────────────────────────────────────\n");

        for (var entry : registry.getModelsByProvider().entrySet()) {
            String provider = entry.getKey();
            boolean hasKey = keyStore.hasKey(provider);
            String status = hasKey ? "✓ Configured" : "✗ Not configured";
            sb.append(String.format("  %-12s %s\n", provider, status));
        }

        sb.append("──────────────────────────────────────\n");
        sb.append("Use /key set <provider> <key> to configure.\n");
        return sb.toString();
    }

    private String handleKeySet(String args) {
        String[] parts = args.split("\\s+", 2);
        if (parts.length < 2) {
            return "Usage: /key set <provider> <api-key>";
        }

        String provider = parts[0];
        String apiKey = parts[1];
        var keyStore = harnessOrchestrator.getLlmClientFactory().getApiKeyStore();
        keyStore.saveKey(provider, apiKey);
        return "✓ API Key saved for " + provider + " (stored locally at ~/.aicode/keys.json)";
    }

    private String handleKeyRemove(String provider) {
        var keyStore = harnessOrchestrator.getLlmClientFactory().getApiKeyStore();
        keyStore.removeKey(provider);
        return "✓ API Key removed for " + provider;
    }

    private String handleMessage(ParsedCommand command) {
        return handleMessage(command, null);
    }

    /**
     * 处理消息（支持流式输出）
     */
    private String handleMessage(ParsedCommand command, java.util.function.Consumer<String> onToken) {
        String message = command.getMessage();
        if (message == null || message.isEmpty()) {
            return "";
        }

        // 获取当前会话
        com.example.management.model.Session currentSession = sessionManager.getCurrentSession();
        String sessionId = currentSession.getSessionId();

        // 创建用户消息并保存到历史
        Message userMessage = Message.builder()
            .role(Role.USER)
            .content(message)
            .build();
        sessionManager.addMessageToHistory(userMessage);

        // 调用核心模块（流式或同步）
        String response;
        if (onToken != null) {
            response = harnessOrchestrator.processMessageStreaming(sessionId, message, onToken);
        } else {
            response = harnessOrchestrator.processMessage(sessionId, message);
        }

        // 创建AI响应消息并保存到历史
        Message aiMessage = Message.builder()
            .role(Role.ASSISTANT)
            .content(response)
            .build();
        sessionManager.addMessageToHistory(aiMessage);

        return outputFormatter.formatAIResponse(response);
    }

    private String handleExit() {
        // 退出前归档当前会话
        com.example.management.model.Session currentSession = sessionManager.getCurrentSession();
        if (currentSession != null && !currentSession.getMessages().isEmpty()) {
            try {
                sessionManager.archiveSession(currentSession.getSessionId());
            } catch (Exception e) {
                // 忽略归档失败
            }
        }
        return "Goodbye! Thank you for using AI Code Agent.";
    }
}
