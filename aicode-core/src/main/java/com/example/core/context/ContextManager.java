package com.example.core.context;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 上下文管理器
 *
 * 管理所有上下文信息，支持持久化和故障恢复。
 */
public class ContextManager {

    private final Map<String, Context> contexts = new ConcurrentHashMap<>();
    private final ContextPersistence persistence;

    public ContextManager() {
        this(new ContextPersistence());
    }

    public ContextManager(ContextPersistence persistence) {
        this.persistence = persistence;
        recovery();
    }

    public Context createContext(String sessionId, ContextType type) {
        Context context = new Context(sessionId, type);
        contexts.put(context.getId(), context);
        saveSnapshot(context);
        return context;
    }

    public Optional<Context> getContext(String contextId) {
        return Optional.ofNullable(contexts.get(contextId));
    }

    public Context getOrCreateBySessionId(String sessionId, ContextType type) {
        return contexts.values().stream()
            .filter(c -> sessionId.equals(c.getSessionId()))
            .findFirst()
            .orElseGet(() -> createContext(sessionId, type));
    }

    public void addMessage(String contextId, Message message) {
        Context context = contexts.get(contextId);
        if (context != null) {
            context.addMessage(message);
            saveSnapshot(context);
        }
    }

    public void removeContext(String contextId) {
        Context context = contexts.remove(contextId);
        if (context != null) {
            persistence.delete(context.getSessionId());
        }
    }

    public void clearContexts() {
        contexts.clear();
    }

    /**
     * 故障恢复
     */
    private void recovery() {
        persistence.recover();
        for (var snapshot : persistence.getAllSnapshots().values()) {
            Context context = new Context(snapshot.sessionId(), ContextType.valueOf(snapshot.type()));
            for (var msg : snapshot.messages()) {
                Message message = new Message(msg.id(), Message.MessageType.valueOf(msg.type()),
                    msg.content(), msg.sessionId());
                context.addMessage(message);
            }
            if (snapshot.variables() != null) {
                context.getVariables().putAll(snapshot.variables());
            }
            contexts.put(context.getId(), context);
        }
    }

    /**
     * 保存快照到持久化层
     */
    private void saveSnapshot(Context context) {
        var snapshot = new ContextPersistence.ContextSnapshot(
            context.getSessionId(),
            context.getType().name(),
            context.getMessages().stream()
                .map(m -> new ContextPersistence.MessageSnapshot(
                    m.getId(), m.getType().name(), m.getContent(),
                    m.getSessionId(), m.getTimestamp() != null ? m.getTimestamp().toString() : null
                ))
                .collect(Collectors.toList()),
            context.getVariables()
        );
        persistence.saveSnapshot(context.getSessionId(), snapshot);
    }

    /**
     * 手动触发同步
     */
    public void flush() {
        for (var context : contexts.values()) {
            saveSnapshot(context);
        }
        persistence.sync();
    }

    public ContextPersistence getPersistence() {
        return persistence;
    }
}
