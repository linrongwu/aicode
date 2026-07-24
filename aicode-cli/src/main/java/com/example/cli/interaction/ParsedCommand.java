package com.example.cli.interaction;

import java.util.HashMap;
import java.util.Map;

/**
 * 解析后的命令
 */
public class ParsedCommand {

    private final CommandType type;
    private final Map<String, String> args;

    public ParsedCommand(CommandType type, Map<String, String> args) {
        this.type = type;
        this.args = args;
    }

    public ParsedCommand(CommandType type) {
        this(type, new HashMap<>());
    }

    public CommandType getType() {
        return type;
    }

    public Map<String, String> getArgs() {
        return args;
    }

    public String getArg(String key) {
        return args.get(key);
    }

    public String getArg(String key, String defaultValue) {
        return args.getOrDefault(key, defaultValue);
    }

    public String getMessage() {
        return args.get("content");
    }

    public String getTarget() {
        return args.get("target");
    }
}
