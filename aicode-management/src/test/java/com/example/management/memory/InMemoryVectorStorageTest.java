package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * InMemoryVectorStorage 单元测试
 */
class InMemoryVectorStorageTest {

    private InMemoryVectorStorage vectorStorage;

    @BeforeEach
    void setUp() {
        vectorStorage = new InMemoryVectorStorage(new SimpleEmbeddingService());
    }

    @Test
    void testSave() {
        Message message = createTestMessage("Hello");

        vectorStorage.save("session-1", message);

        assertEquals(1, vectorStorage.count());
    }

    @Test
    void testSaveMultiple() {
        vectorStorage.save("session-1", createTestMessage("Msg 1"));
        vectorStorage.save("session-1", createTestMessage("Msg 2"));
        vectorStorage.save("session-1", createTestMessage("Msg 3"));

        assertEquals(3, vectorStorage.count());
    }

    @Test
    void testSaveBatch() {
        List<Message> messages = List.of(
            createTestMessage("Batch 1"),
            createTestMessage("Batch 2"),
            createTestMessage("Batch 3")
        );

        vectorStorage.saveBatch("session-1", messages);

        assertEquals(3, vectorStorage.count());
    }

    @Test
    void testSearchBySession() {
        vectorStorage.save("session-1", createTestMessage("Session 1 Msg 1"));
        vectorStorage.save("session-1", createTestMessage("Session 1 Msg 2"));
        vectorStorage.save("session-2", createTestMessage("Session 2 Msg 1"));

        List<Message> results = vectorStorage.searchBySession("session-1", 10);

        assertEquals(2, results.size());
        assertTrue(results.stream()
            .allMatch(m -> m.getContent().contains("Session 1")));
    }

    @Test
    void testSearchBySessionWithLimit() {
        for (int i = 0; i < 10; i++) {
            vectorStorage.save("session-1", createTestMessage("Message " + i));
        }

        List<Message> results = vectorStorage.searchBySession("session-1", 5);

        assertEquals(5, results.size());
    }

    @Test
    void testSearchBySessionNotFound() {
        vectorStorage.save("session-1", createTestMessage("Msg"));

        List<Message> results = vectorStorage.searchBySession("nonexistent", 10);

        assertTrue(results.isEmpty());
    }

    @Test
    void testSearchSimilar() {
        vectorStorage.save("session-1", createTestMessage("Java programming"));
        vectorStorage.save("session-1", createTestMessage("Python coding"));
        vectorStorage.save("session-1", createTestMessage("Java development"));

        List<Message> results = vectorStorage.searchSimilar("Java", 2);

        assertNotNull(results);
        assertTrue(results.size() <= 2);
    }

    @Test
    void testSearchSimilarEmpty() {
        List<Message> results = vectorStorage.searchSimilar("anything", 5);
        assertTrue(results.isEmpty());
    }

    @Test
    void testDeleteBySession() {
        vectorStorage.save("session-1", createTestMessage("Msg 1"));
        vectorStorage.save("session-1", createTestMessage("Msg 2"));
        vectorStorage.save("session-2", createTestMessage("Msg 3"));

        vectorStorage.deleteBySession("session-1");

        assertEquals(1, vectorStorage.count());
        List<Message> remaining = vectorStorage.searchBySession("session-2", 10);
        assertEquals(1, remaining.size());
    }

    @Test
    void testDeleteBySessionNotFound() {
        vectorStorage.save("session-1", createTestMessage("Msg"));

        // 删除不存在的会话不应影响现有数据
        vectorStorage.deleteBySession("nonexistent");

        assertEquals(1, vectorStorage.count());
    }

    @Test
    void testDeleteBySessionAll() {
        vectorStorage.save("session-1", createTestMessage("Msg 1"));
        vectorStorage.save("session-1", createTestMessage("Msg 2"));

        vectorStorage.deleteBySession("session-1");

        assertEquals(0, vectorStorage.count());
    }

    @Test
    void testCount() {
        assertEquals(0, vectorStorage.count());

        vectorStorage.save("s1", createTestMessage("Msg 1"));
        assertEquals(1, vectorStorage.count());

        vectorStorage.save("s1", createTestMessage("Msg 2"));
        assertEquals(2, vectorStorage.count());

        vectorStorage.save("s2", createTestMessage("Msg 3"));
        assertEquals(3, vectorStorage.count());
    }

    @Test
    void testMultipleSessions() {
        vectorStorage.save("s1", createTestMessage("S1 Msg 1"));
        vectorStorage.save("s1", createTestMessage("S1 Msg 2"));
        vectorStorage.save("s2", createTestMessage("S2 Msg 1"));
        vectorStorage.save("s3", createTestMessage("S3 Msg 1"));
        vectorStorage.save("s3", createTestMessage("S3 Msg 2"));

        assertEquals(5, vectorStorage.count());
        assertEquals(2, vectorStorage.searchBySession("s1", 10).size());
        assertEquals(1, vectorStorage.searchBySession("s2", 10).size());
        assertEquals(2, vectorStorage.searchBySession("s3", 10).size());
    }

    // ==================== 辅助方法 ====================

    private Message createTestMessage(String content) {
        return Message.builder()
            .role(Role.USER)
            .content(content)
            .build();
    }
}
