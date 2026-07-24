package com.example.management.session;

import com.example.management.memory.FileStorage;
import com.example.management.memory.InMemoryVectorStorage;
import com.example.management.memory.MemoryManagerImpl;
import com.example.management.model.Message;
import com.example.management.model.Role;
import com.example.management.model.Session;
import com.example.management.model.SessionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SessionManagerImpl 单元测试
 */
class SessionManagerImplTest {

    private SessionManagerImpl sessionManager;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        FileStorage fileStorage = new FileStorage(tempDir.toString());
        InMemoryVectorStorage vectorStorage = new InMemoryVectorStorage(new com.example.management.memory.SimpleEmbeddingService());
        MemoryManagerImpl memoryManager = new MemoryManagerImpl(fileStorage, vectorStorage);
        sessionManager = new SessionManagerImpl(memoryManager);
    }

    // ==================== 会话创建测试 ====================

    @Test
    void testCreateSession() {
        Session session = sessionManager.createSession("Test Session");

        assertNotNull(session);
        assertNotNull(session.getSessionId());
        assertEquals("Test Session", session.getName());
        assertEquals(SessionStatus.ACTIVE, session.getStatus());
        assertNotNull(session.getCreatedAt());
        assertNotNull(session.getMessages());
        assertTrue(session.getMessages().isEmpty());
    }

    @Test
    void testCreateMultipleSessions() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");
        Session s3 = sessionManager.createSession("Session 3");

        List<Session> all = sessionManager.getAllSessions();
        assertEquals(3, all.size());

        // 最后创建的应该是当前会话
        assertEquals(s3, sessionManager.getCurrentSession());
    }

    // ==================== 会话切换测试 ====================

    @Test
    void testSwitchSession() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");

        sessionManager.switchSession(s1.getSessionId());

        assertEquals(s1, sessionManager.getCurrentSession());
    }

    @Test
    void testSwitchToNonexistentSession() {
        assertThrows(IllegalArgumentException.class, () -> {
            sessionManager.switchSession("nonexistent-id");
        });
    }

    @Test
    void testGetCurrentSessionAutoCreate() {
        // 首次调用应自动创建默认会话
        Session current = sessionManager.getCurrentSession();

        assertNotNull(current);
        assertEquals("default", current.getName());
    }

    // ==================== 会话删除测试 ====================

    @Test
    void testDeleteSession() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");

        sessionManager.deleteSession(s1.getSessionId());

        List<Session> all = sessionManager.getAllSessions();
        assertEquals(1, all.size());
        assertFalse(all.stream().anyMatch(s -> s.getName().equals("Session 1")));
    }

    @Test
    void testDeleteCurrentSession() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");

        // 删除当前会话
        sessionManager.deleteSession(s2.getSessionId());

        // 应该切换到其他会话
        assertNotEquals(s2, sessionManager.getCurrentSession());
    }

    @Test
    void testDeleteAllSessions() {
        Session s1 = sessionManager.createSession("Session 1");
        sessionManager.deleteSession(s1.getSessionId());

        // 删除所有会话后，getCurrentSession应创建新的默认会话
        Session current = sessionManager.getCurrentSession();
        assertNotNull(current);
        assertEquals("default", current.getName());
    }

    @Test
    void testDeleteNonexistentSession() {
        // 删除不存在的会话不应抛出异常
        assertDoesNotThrow(() -> sessionManager.deleteSession("nonexistent"));
    }

    // ==================== 消息历史测试 ====================

    @Test
    void testAddMessageToHistory() {
        sessionManager.createSession("Test");
        Message msg = createTestMessage(Role.USER, "Hello");

        sessionManager.addMessageToHistory(msg);

        Session current = sessionManager.getCurrentSession();
        assertEquals(1, current.getMessages().size());
        assertEquals("Hello", current.getMessages().get(0).getContent());
    }

    @Test
    void testAddMultipleMessages() {
        sessionManager.createSession("Test");

        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Msg 1"));
        sessionManager.addMessageToHistory(createTestMessage(Role.ASSISTANT, "Msg 2"));
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Msg 3"));

        Session current = sessionManager.getCurrentSession();
        assertEquals(3, current.getMessages().size());
    }

    @Test
    void testGetSessionHistory() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");

        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Msg for S1"));
        sessionManager.switchSession(s1.getSessionId());

        List<Message> history1 = sessionManager.getSessionHistory(s1.getSessionId());
        List<Message> history2 = sessionManager.getSessionHistory(s2.getSessionId());

        assertEquals(0, history1.size());
        assertEquals(1, history2.size());
    }

    @Test
    void testGetSessionHistoryNonexistent() {
        List<Message> history = sessionManager.getSessionHistory("nonexistent");
        assertNotNull(history);
        assertTrue(history.isEmpty());
    }

    @Test
    void testClearHistory() {
        Session s1 = sessionManager.createSession("Session 1");
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Msg 1"));
        sessionManager.addMessageToHistory(createTestMessage(Role.ASSISTANT, "Msg 2"));

        sessionManager.clearHistory(s1.getSessionId());

        List<Message> history = sessionManager.getSessionHistory(s1.getSessionId());
        assertTrue(history.isEmpty());
    }

    @Test
    void testClearHistoryNonexistent() {
        // 清空不存在的会话不应抛出异常
        assertDoesNotThrow(() -> sessionManager.clearHistory("nonexistent"));
    }

    // ==================== 会话归档测试 ====================

    @Test
    void testArchiveSession() {
        Session s1 = sessionManager.createSession("To Archive");
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Archive me"));

        sessionManager.archiveSession(s1.getSessionId());

        // 应该从活跃列表中移除
        List<Session> active = sessionManager.getAllSessions();
        assertFalse(active.stream().anyMatch(s -> s.getName().equals("To Archive")));
    }

    @Test
    void testArchiveCurrentSession() {
        Session s1 = sessionManager.createSession("Session 1");
        Session s2 = sessionManager.createSession("Session 2");

        sessionManager.switchSession(s1.getSessionId());
        sessionManager.archiveSession(s1.getSessionId());

        // 应该切换到其他会话
        assertNotEquals(s1, sessionManager.getCurrentSession());
    }

    @Test
    void testArchiveNonexistentSession() {
        assertThrows(IllegalArgumentException.class, () -> {
            sessionManager.archiveSession("nonexistent");
        });
    }

    // ==================== 会话恢复测试 ====================

    @Test
    void testRestoreSession() {
        // 创建并归档会话
        Session s1 = sessionManager.createSession("To Restore");
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Restore me"));
        sessionManager.archiveSession(s1.getSessionId());

        // 恢复会话
        Session restored = sessionManager.restoreSession(s1.getSessionId());

        assertNotNull(restored);
        assertEquals("To Restore", restored.getName());
        assertEquals(SessionStatus.ACTIVE, restored.getStatus());

        // 应该出现在活跃列表中
        List<Session> active = sessionManager.getAllSessions();
        assertTrue(active.stream().anyMatch(s -> s.getName().equals("To Restore")));
    }

    @Test
    void testRestoreNonexistentSession() {
        Session result = sessionManager.restoreSession("nonexistent");
        assertNull(result);
    }

    // ==================== 语义检索测试 ====================

    @Test
    void testSearchSimilar() {
        sessionManager.createSession("Test");
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Java programming"));
        sessionManager.addMessageToHistory(createTestMessage(Role.ASSISTANT, "Python coding"));

        List<Message> results = sessionManager.searchSimilar("Java", 5);

        assertNotNull(results);
        // 搜索结果应该包含相关消息
    }

    // ==================== 集成测试 ====================

    @Test
    void testCompleteWorkflow() {
        // 1. 创建多个会话
        Session s1 = sessionManager.createSession("Project A");
        Session s2 = sessionManager.createSession("Project B");

        // 2. 在不同会话中添加消息
        sessionManager.switchSession(s1.getSessionId());
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Hello A"));
        sessionManager.switchSession(s2.getSessionId());
        sessionManager.addMessageToHistory(createTestMessage(Role.USER, "Hello B"));

        // 3. 验证会话隔离
        List<Message> history1 = sessionManager.getSessionHistory(s1.getSessionId());
        List<Message> history2 = sessionManager.getSessionHistory(s2.getSessionId());
        assertEquals(1, history1.size());
        assertEquals(1, history2.size());

        // 4. 归档会话
        sessionManager.archiveSession(s1.getSessionId());
        assertEquals(1, sessionManager.getAllSessions().size());

        // 5. 恢复会话
        Session restored = sessionManager.restoreSession(s1.getSessionId());
        assertNotNull(restored);
        assertEquals(1, restored.getMessages().size());

        // 6. 删除恢复的会话
        sessionManager.deleteSession(s1.getSessionId());
        assertEquals(1, sessionManager.getAllSessions().size());

        // 7. 删除剩余会话
        sessionManager.deleteSession(s2.getSessionId());
        assertEquals(0, sessionManager.getAllSessions().size());
    }

    @Test
    void testSessionMetadata() {
        Session s1 = sessionManager.createSession("With Metadata");
        s1.getMetadata().put("model", "gpt-4");
        s1.getMetadata().put("temperature", 0.7);

        sessionManager.switchSession(s1.getSessionId());
        Session current = sessionManager.getCurrentSession();

        assertEquals("gpt-4", current.getMetadata().get("model"));
        assertEquals(0.7, current.getMetadata().get("temperature"));
    }

    @Test
    void testConcurrentAccess() throws InterruptedException {
        // 创建多个线程同时操作
        Thread[] threads = new Thread[5];
        for (int i = 0; i < threads.length; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                sessionManager.createSession("Session " + index);
                sessionManager.addMessageToHistory(
                    createTestMessage(Role.USER, "Message from thread " + index));
            });
        }

        // 启动所有线程
        for (Thread t : threads) {
            t.start();
        }

        // 等待所有线程完成
        for (Thread t : threads) {
            t.join();
        }

        // 验证没有异常，所有会话都创建成功
        assertEquals(5, sessionManager.getAllSessions().size());
    }

    // ==================== 辅助方法 ====================

    private Message createTestMessage(Role role, String content) {
        return Message.builder()
            .role(role)
            .content(content)
            .build();
    }
}
