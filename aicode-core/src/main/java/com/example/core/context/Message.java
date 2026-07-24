package com.example.core.context;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * 核心层消息
 */
public class Message {

    public enum MessageType {
        USER, ASSISTANT, SYSTEM, TOOL_CALL, TOOL_RESULT
    }

    private String id;
    private MessageType type;
    private String content;
    private String sessionId;
    private Instant timestamp;
    private Map<String, Object> metadata;

    public Message() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = Instant.now();
    }

    public Message(String id, MessageType type, String content, String sessionId) {
        this.id = id;
        this.type = type;
        this.content = content;
        this.sessionId = sessionId;
        this.timestamp = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public MessageType getType() { return type; }
    public void setType(MessageType type) { this.type = type; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}
