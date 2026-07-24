package com.example.core.harness;

import com.example.core.context.Context;
import com.example.core.context.ContextManager;
import com.example.core.context.ContextType;
import com.example.core.context.Message;

/**
 * 消息处理器
 * 处理用户消息并协调Prompt/Context引擎
 */
public class MessageHandler {

    private final ContextManager contextManager;

    public MessageHandler(ContextManager contextManager) {
        this.contextManager = contextManager;
    }

    /**
     * 处理用户消息，构建完整上下文
     */
    public Message processUserMessage(String sessionId, String content) {
        Context context = contextManager.getOrCreateBySessionId(sessionId, ContextType.SESSION);
        Message userMsg = new Message();
        userMsg.setType(Message.MessageType.USER);
        userMsg.setContent(content);
        userMsg.setSessionId(sessionId);
        context.addMessage(userMsg);
        return userMsg;
    }

    /**
     * 构建上下文摘要（用于 Prompt 注入）
     */
    public String buildContextSummary(String sessionId, int maxMessages) {
        Context context = contextManager.getOrCreateBySessionId(sessionId, ContextType.SESSION);
        var recentMessages = context.getRecentMessages(maxMessages);

        StringBuilder sb = new StringBuilder();
        for (Message msg : recentMessages) {
            sb.append(msg.getType()).append(": ").append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 保存AI响应到上下文
     */
    public void saveAssistantMessage(String sessionId, String content) {
        Context context = contextManager.getOrCreateBySessionId(sessionId, ContextType.SESSION);
        Message aiMsg = new Message();
        aiMsg.setType(Message.MessageType.ASSISTANT);
        aiMsg.setContent(content);
        aiMsg.setSessionId(sessionId);
        context.addMessage(aiMsg);
    }
}
