package com.example.core.context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 上下文
 */
public class Context {

    private String id;
    private String sessionId;
    private ContextType type;
    private Map<String, Object> metadata;
    private List<Message> messages;
    private Map<String, String> variables;

    public Context() {
        this.id = UUID.randomUUID().toString();
        this.messages = new ArrayList<>();
        this.metadata = new HashMap<>();
        this.variables = new HashMap<>();
    }

    public Context(String sessionId, ContextType type) {
        this();
        this.sessionId = sessionId;
        this.type = type;
    }

    public void addMessage(Message message) {
        this.messages.add(message);
    }

    public List<Message> getRecentMessages(int count) {
        int size = messages.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(messages.subList(start, size));
    }

    public void setVariable(String key, String value) {
        variables.put(key, value);
    }

    public String getVariable(String key) {
        return variables.get(key);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public ContextType getType() { return type; }
    public void setType(ContextType type) { this.type = type; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    public List<Message> getMessages() { return messages; }
    public void setMessages(List<Message> messages) { this.messages = messages; }
    public Map<String, String> getVariables() { return variables; }
    public void setVariables(Map<String, String> variables) { this.variables = variables; }
}
