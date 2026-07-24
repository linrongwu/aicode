package com.example.management.session;

import com.example.management.memory.MemoryManager;
import com.example.management.model.Message;
import com.example.management.model.Session;
import com.example.management.model.SessionStatus;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 会话管理器实现
 * 管理会话的生命周期和消息历史
 */
@Slf4j
public class SessionManagerImpl implements SessionManager {

    private final MemoryManager memoryManager;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private Session currentSession;

    public SessionManagerImpl(MemoryManager memoryManager) {
        this.memoryManager = memoryManager;
        log.info("SessionManager initialized");
    }

    @Override
    public Session createSession(String name) {
        Session session = Session.builder()
            .name(name)
            .status(SessionStatus.ACTIVE)
            .build();

        sessions.put(session.getSessionId(), session);
        currentSession = session;

        log.info("Created session: {} ({})", name, session.getSessionId());
        return session;
    }

    @Override
    public void switchSession(String sessionId) {
        Session session = sessions.get(sessionId);
        if (session == null) {
            // 尝试从长期存储恢复
            session = restoreSession(sessionId);
        }

        if (session == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }

        currentSession = session;
        log.info("Switched to session: {}", sessionId);
    }

    @Override
    public Session getCurrentSession() {
        if (currentSession == null) {
            // 自动创建默认会话
            currentSession = createSession("default");
        }
        return currentSession;
    }

    @Override
    public void deleteSession(String sessionId) {
        Session removed = sessions.remove(sessionId);
        if (removed != null) {
            // 清理向量存储
            memoryManager.deleteBySession(sessionId);
            log.info("Deleted session: {}", sessionId);

            // 如果删除的是当前会话，切换到第一个可用会话
            if (removed == currentSession) {
                currentSession = sessions.isEmpty() ? null : sessions.values().iterator().next();
            }
        }
    }

    @Override
    public List<Session> getAllSessions() {
        return new ArrayList<>(sessions.values());
    }

    @Override
    public List<Message> getSessionHistory(String sessionId) {
        Session session = sessions.get(sessionId);
        if (session == null) {
            return List.of();
        }
        return session.getMessages();
    }

    @Override
    public void addMessageToHistory(Message message) {
        Session session = getCurrentSession();
        session.getMessages().add(message);
        session.setLastModified(Instant.now());

        // 同时保存到向量数据库
        memoryManager.saveToVector(session.getSessionId(), message);

        log.debug("Added message to session: {}", session.getSessionId());
    }

    @Override
    public void clearHistory(String sessionId) {
        Session session = sessions.get(sessionId);
        if (session != null) {
            session.getMessages().clear();
            session.setLastModified(Instant.now());
            memoryManager.deleteBySession(sessionId);
            log.info("Cleared history for session: {}", sessionId);
        }
    }

    @Override
    public void archiveSession(String sessionId) {
        Session session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }

        // 归档到压缩文件
        memoryManager.archiveSession(session);

        // 更新状态
        session.setStatus(SessionStatus.ARCHIVED);

        // 从内存中移除
        sessions.remove(sessionId);

        // 如果归档的是当前会话，切换到下一个
        if (session == currentSession) {
            currentSession = sessions.isEmpty() ? null : sessions.values().iterator().next();
        }

        log.info("Archived session: {}", sessionId);
    }

    @Override
    public Session restoreSession(String sessionId) {
        Session session = memoryManager.restoreSession(sessionId);
        if (session != null) {
            session.setStatus(SessionStatus.ACTIVE);
            sessions.put(sessionId, session);
            log.info("Restored session: {}", sessionId);
        }
        return session;
    }

    @Override
    public List<Message> searchSimilar(String query, int topK) {
        return memoryManager.searchSimilar(query, topK);
    }
}
