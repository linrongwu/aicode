package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Session;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 记忆管理器实现
 * 管理短期记忆（内存）和长期记忆（压缩文件 + 向量数据库）
 */
@Slf4j
public class MemoryManagerImpl implements MemoryManager {

    private final Map<String, Object> shortTermMemory = new ConcurrentHashMap<>();
    private final LongTermStorage fileStorage;
    private final VectorStorage vectorStorage;

    public MemoryManagerImpl(LongTermStorage fileStorage, VectorStorage vectorStorage) {
        this.fileStorage = fileStorage;
        this.vectorStorage = vectorStorage;
        log.info("MemoryManager initialized");
    }

    // ==================== 短期记忆（内存） ====================

    @Override
    public void saveShortTerm(String key, Object value) {
        shortTermMemory.put(key, value);
        log.debug("Saved to short-term memory: {}", key);
    }

    @Override
    public Object getShortTerm(String key) {
        return shortTermMemory.get(key);
    }

    @Override
    public void clearShortTerm() {
        shortTermMemory.clear();
        log.info("Cleared short-term memory");
    }

    // ==================== 长期记忆（压缩文件） ====================

    @Override
    public void archiveSession(Session session) {
        fileStorage.archiveSession(session);
        log.info("Archived session: {}", session.getSessionId());
    }

    @Override
    public Session restoreSession(String sessionId) {
        Session session = fileStorage.restoreSession(sessionId);
        if (session != null) {
            log.info("Restored session: {}", sessionId);
        }
        return session;
    }

    @Override
    public List<String> listArchivedSessions() {
        return fileStorage.listArchivedSessions();
    }

    @Override
    public void deleteArchivedSession(String sessionId) {
        fileStorage.deleteSession(sessionId);
        log.info("Deleted archived session: {}", sessionId);
    }

    // ==================== 长期记忆（向量数据库） ====================

    @Override
    public void saveToVector(String sessionId, Message message) {
        vectorStorage.save(sessionId, message);
        log.debug("Saved message to vector DB: {}", message.getMessageId());
    }

    @Override
    public void saveBatchToVector(String sessionId, List<Message> messages) {
        vectorStorage.saveBatch(sessionId, messages);
        log.info("Batch saved {} messages to vector DB", messages.size());
    }

    @Override
    public List<Message> searchSimilar(String query, int topK) {
        return vectorStorage.searchSimilar(query, topK);
    }

    @Override
    public List<Message> searchBySession(String sessionId, int limit) {
        return vectorStorage.searchBySession(sessionId, limit);
    }

    @Override
    public void deleteBySession(String sessionId) {
        vectorStorage.deleteBySession(sessionId);
        log.info("Deleted vectors for session: {}", sessionId);
    }

    @Override
    public long vectorCount() {
        return vectorStorage.count();
    }
}
