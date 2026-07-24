package com.example.management.memory;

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
 * FileStorage 单元测试
 */
class FileStorageTest {

    private FileStorage fileStorage;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        fileStorage = new FileStorage(tempDir.toString());
    }

    @Test
    void testArchiveSession() {
        Session session = createTestSession("test-1", "Test Session");
        session.getMessages().add(createTestMessage(Role.USER, "Hello"));

        fileStorage.archiveSession(session);

        // 验证文件已创建
        List<String> archived = fileStorage.listArchivedSessions();
        assertTrue(archived.contains("test-1"));
    }

    @Test
    void testRestoreSession() {
        Session session = createTestSession("restore-1", "Restore Session");
        session.getMessages().add(createTestMessage(Role.USER, "Message 1"));
        session.getMessages().add(createTestMessage(Role.ASSISTANT, "Message 2"));

        fileStorage.archiveSession(session);
        Session restored = fileStorage.restoreSession("restore-1");

        assertNotNull(restored);
        assertEquals("restore-1", restored.getSessionId());
        assertEquals("Restore Session", restored.getName());
        assertEquals(2, restored.getMessages().size());
        assertEquals("Message 1", restored.getMessages().get(0).getContent());
        assertEquals("Message 2", restored.getMessages().get(1).getContent());
    }

    @Test
    void testRestoreNonexistentSession() {
        Session result = fileStorage.restoreSession("nonexistent");
        assertNull(result);
    }

    @Test
    void testListArchivedSessions() {
        fileStorage.archiveSession(createTestSession("s1", "S1"));
        fileStorage.archiveSession(createTestSession("s2", "S2"));
        fileStorage.archiveSession(createTestSession("s3", "S3"));

        List<String> sessions = fileStorage.listArchivedSessions();

        assertEquals(3, sessions.size());
        assertTrue(sessions.contains("s1"));
        assertTrue(sessions.contains("s2"));
        assertTrue(sessions.contains("s3"));
    }

    @Test
    void testListArchivedSessionsEmpty() {
        List<String> sessions = fileStorage.listArchivedSessions();
        assertNotNull(sessions);
        assertTrue(sessions.isEmpty());
    }

    @Test
    void testDeleteSession() {
        fileStorage.archiveSession(createTestSession("to-delete", "To Delete"));

        assertTrue(fileStorage.listArchivedSessions().contains("to-delete"));

        fileStorage.deleteSession("to-delete");

        assertFalse(fileStorage.listArchivedSessions().contains("to-delete"));
    }

    @Test
    void testDeleteNonexistentSession() {
        // 删除不存在的会话不应抛出异常
        assertDoesNotThrow(() -> fileStorage.deleteSession("nonexistent"));
    }

    @Test
    void testArchiveSessionWithMetadata() {
        Session session = createTestSession("with-meta", "With Metadata");
        session.getMetadata().put("model", "gpt-4");
        session.getMetadata().put("count", 42);

        fileStorage.archiveSession(session);
        Session restored = fileStorage.restoreSession("with-meta");

        assertNotNull(restored);
        assertEquals("gpt-4", restored.getMetadata().get("model"));
        assertEquals(42, restored.getMetadata().get("count"));
    }

    @Test
    void testArchiveSessionWithEmptyMessages() {
        Session session = createTestSession("empty", "Empty Messages");

        fileStorage.archiveSession(session);
        Session restored = fileStorage.restoreSession("empty");

        assertNotNull(restored);
        assertTrue(restored.getMessages().isEmpty());
    }

    @Test
    void testOverwriteArchive() {
        Session session1 = createTestSession("overwrite", "Version 1");
        fileStorage.archiveSession(session1);

        Session session2 = createTestSession("overwrite", "Version 2");
        fileStorage.archiveSession(session2);

        Session restored = fileStorage.restoreSession("overwrite");
        assertEquals("Version 2", restored.getName());
    }

    @Test
    void testMultipleArchivesAndDeletes() {
        // 归档多个会话
        for (int i = 0; i < 5; i++) {
            fileStorage.archiveSession(createTestSession("session-" + i, "Session " + i));
        }
        assertEquals(5, fileStorage.listArchivedSessions().size());

        // 删除部分会话
        fileStorage.deleteSession("session-1");
        fileStorage.deleteSession("session-3");

        List<String> remaining = fileStorage.listArchivedSessions();
        assertEquals(3, remaining.size());
        assertFalse(remaining.contains("session-1"));
        assertFalse(remaining.contains("session-3"));
    }

    // ==================== 辅助方法 ====================

    private Session createTestSession(String sessionId, String name) {
        return Session.builder()
            .sessionId(sessionId)
            .name(name)
            .status(SessionStatus.ACTIVE)
            .build();
    }

    private Message createTestMessage(Role role, String content) {
        return Message.builder()
            .role(role)
            .content(content)
            .build();
    }
}
