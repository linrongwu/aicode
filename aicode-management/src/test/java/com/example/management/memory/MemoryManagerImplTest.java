package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Role;
import com.example.management.model.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MemoryManagerImpl 单元测试
 */
class MemoryManagerImplTest {

    private MemoryManagerImpl memoryManager;
    private FileStorage fileStorage;
    private InMemoryVectorStorage vectorStorage;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        // 使用临时目录避免污染真实数据
        fileStorage = new FileStorage(tempDir.toString());
        vectorStorage = new InMemoryVectorStorage(new SimpleEmbeddingService());
        memoryManager = new MemoryManagerImpl(fileStorage, vectorStorage);
    }

    // ==================== 短期记忆测试 ====================

    @Test
    void testSaveAndGetShortTerm() {
        String key = "testKey";
        String value = "testValue";

        memoryManager.saveShortTerm(key, value);
        Object result = memoryManager.getShortTerm(key);

        assertEquals(value, result);
    }

    @Test
    void testGetShortTermNotFound() {
        Object result = memoryManager.getShortTerm("nonexistent");
        assertNull(result);
    }

    @Test
    void testSaveMultipleShortTerm() {
        memoryManager.saveShortTerm("key1", "value1");
        memoryManager.saveShortTerm("key2", "value2");
        memoryManager.saveShortTerm("key3", "value3");

        assertEquals("value1", memoryManager.getShortTerm("key1"));
        assertEquals("value2", memoryManager.getShortTerm("key2"));
        assertEquals("value3", memoryManager.getShortTerm("key3"));
    }

    @Test
    void testOverwriteShortTerm() {
        memoryManager.saveShortTerm("key", "value1");
        memoryManager.saveShortTerm("key", "value2");

        assertEquals("value2", memoryManager.getShortTerm("key"));
    }

    @Test
    void testClearShortTerm() {
        memoryManager.saveShortTerm("key1", "value1");
        memoryManager.saveShortTerm("key2", "value2");

        memoryManager.clearShortTerm();

        assertNull(memoryManager.getShortTerm("key1"));
        assertNull(memoryManager.getShortTerm("key2"));
    }

    @Test
    void testShortTermWithObject() {
        Session session = Session.builder().name("test").build();
        memoryManager.saveShortTerm("session", session);

        Object result = memoryManager.getShortTerm("session");
        assertInstanceOf(Session.class, result);
        assertEquals("test", ((Session) result).getName());
    }

    // ==================== 长期记忆（压缩文件）测试 ====================

    @Test
    void testArchiveAndRestoreSession() {
        // 创建测试会话
        Session session = createTestSession("test-session-1", "Test Session");
        Message msg1 = createTestMessage(Role.USER, "Hello");
        Message msg2 = createTestMessage(Role.ASSISTANT, "Hi there!");
        session.getMessages().add(msg1);
        session.getMessages().add(msg2);

        // 归档
        memoryManager.archiveSession(session);

        // 恢复
        Session restored = memoryManager.restoreSession("test-session-1");

        assertNotNull(restored);
        assertEquals("test-session-1", restored.getSessionId());
        assertEquals("Test Session", restored.getName());
        assertEquals(2, restored.getMessages().size());
        assertEquals("Hello", restored.getMessages().get(0).getContent());
        assertEquals("Hi there!", restored.getMessages().get(1).getContent());
    }

    @Test
    void testRestoreNonexistentSession() {
        Session result = memoryManager.restoreSession("nonexistent");
        assertNull(result);
    }

    @Test
    void testListArchivedSessions() {
        Session session1 = createTestSession("session-1", "Session 1");
        Session session2 = createTestSession("session-2", "Session 2");
        Session session3 = createTestSession("session-3", "Session 3");

        memoryManager.archiveSession(session1);
        memoryManager.archiveSession(session2);
        memoryManager.archiveSession(session3);

        List<String> archived = memoryManager.listArchivedSessions();

        assertEquals(3, archived.size());
        assertTrue(archived.contains("session-1"));
        assertTrue(archived.contains("session-2"));
        assertTrue(archived.contains("session-3"));
    }

    @Test
    void testDeleteArchivedSession() {
        Session session = createTestSession("to-delete", "To Delete");
        memoryManager.archiveSession(session);

        List<String> before = memoryManager.listArchivedSessions();
        assertTrue(before.contains("to-delete"));

        memoryManager.deleteArchivedSession("to-delete");

        List<String> after = memoryManager.listArchivedSessions();
        assertFalse(after.contains("to-delete"));
    }

    @Test
    void testArchiveSessionWithMetadata() {
        Session session = createTestSession("with-metadata", "With Metadata");
        session.getMetadata().put("model", "gpt-4");
        session.getMetadata().put("temperature", 0.7);

        memoryManager.archiveSession(session);
        Session restored = memoryManager.restoreSession("with-metadata");

        assertNotNull(restored);
        assertEquals("gpt-4", restored.getMetadata().get("model"));
        assertEquals(0.7, restored.getMetadata().get("temperature"));
    }

    // ==================== 长期记忆（向量数据库）测试 ====================

    @Test
    void testSaveToVector() {
        Message message = createTestMessage(Role.USER, "Test message");

        memoryManager.saveToVector("session-1", message);

        assertEquals(1, memoryManager.vectorCount());
    }

    @Test
    void testSaveBatchToVector() {
        List<Message> messages = List.of(
            createTestMessage(Role.USER, "Message 1"),
            createTestMessage(Role.ASSISTANT, "Message 2"),
            createTestMessage(Role.USER, "Message 3")
        );

        memoryManager.saveBatchToVector("session-1", messages);

        assertEquals(3, memoryManager.vectorCount());
    }

    @Test
    void testSearchBySession() {
        memoryManager.saveToVector("session-1", createTestMessage(Role.USER, "Session 1 msg 1"));
        memoryManager.saveToVector("session-1", createTestMessage(Role.ASSISTANT, "Session 1 msg 2"));
        memoryManager.saveToVector("session-2", createTestMessage(Role.USER, "Session 2 msg 1"));

        List<Message> results = memoryManager.searchBySession("session-1", 10);

        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(m -> 
            m.getContent().contains("Session 1")));
    }

    @Test
    void testSearchSimilar() {
        memoryManager.saveToVector("session-1", createTestMessage(Role.USER, "Java programming"));
        memoryManager.saveToVector("session-1", createTestMessage(Role.ASSISTANT, "Python coding"));
        memoryManager.saveToVector("session-1", createTestMessage(Role.USER, "Java development"));

        List<Message> results = memoryManager.searchSimilar("Java", 2);

        assertNotNull(results);
        assertTrue(results.size() <= 2);
    }

    @Test
    void testDeleteBySession() {
        memoryManager.saveToVector("session-1", createTestMessage(Role.USER, "Message 1"));
        memoryManager.saveToVector("session-1", createTestMessage(Role.ASSISTANT, "Message 2"));
        memoryManager.saveToVector("session-2", createTestMessage(Role.USER, "Message 3"));

        assertEquals(3, memoryManager.vectorCount());

        memoryManager.deleteBySession("session-1");

        assertEquals(1, memoryManager.vectorCount());
        List<Message> remaining = memoryManager.searchBySession("session-2", 10);
        assertEquals(1, remaining.size());
    }

    // ==================== 集成测试 ====================

    @Test
    void testFullWorkflow() {
        // 1. 创建会话
        Session session = createTestSession("workflow-test", "Workflow Test");
        memoryManager.saveShortTerm("currentSession", session);

        // 2. 添加消息并保存到向量库
        Message msg1 = createTestMessage(Role.USER, "What is Java?");
        memoryManager.saveToVector(session.getSessionId(), msg1);

        // 3. 搜索相似消息
        List<Message> similar = memoryManager.searchSimilar("Java", 5);
        assertFalse(similar.isEmpty());

        // 4. 归档会话
        session.getMessages().add(msg1);
        memoryManager.archiveSession(session);

        // 5. 从内存移除（模拟）
        memoryManager.clearShortTerm();

        // 6. 恢复会话
        Session restored = memoryManager.restoreSession("workflow-test");
        assertNotNull(restored);
        assertEquals(1, restored.getMessages().size());
    }

    // ==================== 辅助方法 ====================

    private Session createTestSession(String sessionId, String name) {
        return Session.builder()
            .sessionId(sessionId)
            .name(name)
            .build();
    }

    private Message createTestMessage(Role role, String content) {
        return Message.builder()
            .role(role)
            .content(content)
            .build();
    }
}
