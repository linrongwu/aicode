package com.example.cli.interaction;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户输入解析器
 * 负责解析用户输入并转换为内部命令
 */
public class UserInputParser {

    /**
     * 解析用户输入
     */
    public ParsedCommand parseInput(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new ParsedCommand(CommandType.NONE);
        }

        String trimmed = input.trim();

        // 检查是否是命令
        if (trimmed.startsWith("/")) {
            return parseCommand(trimmed);
        }

        // 否则是普通消息
        return new ParsedCommand(CommandType.MESSAGE, Map.of("content", trimmed));
    }

    /**
     * 解析命令
     */
    private ParsedCommand parseCommand(String input) {
        String[] parts = input.split("\\s+", 2);
        String commandStr = parts[0].toLowerCase();
        String argsStr = parts.length > 1 ? parts[1].trim() : "";

        CommandType type = parseCommandType(commandStr);
        Map<String, String> args = parseArguments(commandStr, argsStr);

        return new ParsedCommand(type, args);
    }

    /**
     * 解析命令类型
     */
    private CommandType parseCommandType(String commandStr) {
        return switch (commandStr) {
            case "/help" -> CommandType.HELP;
            case "/clear" -> CommandType.CLEAR;
            case "/list" -> CommandType.LIST;
            case "/new" -> CommandType.NEW;
            case "/switch" -> CommandType.SWITCH;
            case "/delete" -> CommandType.DELETE;
            case "/models" -> CommandType.MODELS;
            case "/model" -> CommandType.MODEL;
            case "/skill" -> CommandType.SKILL;
            case "/key" -> CommandType.KEY;
            case "/status" -> CommandType.STATUS;
            case "/exit", "/quit" -> CommandType.EXIT;
            default -> CommandType.UNKNOWN;
        };
    }

    /**
     * 解析参数
     */
    private Map<String, String> parseArguments(String command, String argsStr) {
        Map<String, String> args = new HashMap<>();

        if (argsStr.isEmpty()) {
            return args;
        }

        // 对于需要target参数的命令
        if (isTargetCommand(command)) {
            args.put("target", argsStr);
        } else {
            // 解析 --key value 格式的参数
            String[] parts = argsStr.split("\\s+");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].startsWith("--") && i + 1 < parts.length) {
                    String key = parts[i].substring(2);
                    String value = parts[i + 1];
                    args.put(key, value);
                    i++; // 跳过value
                } else if (parts[i].startsWith("--")) {
                    // 布尔参数
                    args.put(parts[i].substring(2), "true");
                } else if (!args.containsKey("content")) {
                    // 第一个非--开头的参数作为content
                    args.put("content", argsStr);
                    break;
                }
            }
        }

        return args;
    }

    /**
     * 判断是否是需要target参数的命令
     */
    private boolean isTargetCommand(String command) {
        return switch (command) {
            case "/switch", "/delete", "/model", "/new" -> true;
            default -> false;
        };
    }
}
