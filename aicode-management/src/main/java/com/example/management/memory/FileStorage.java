package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Session;
import com.example.management.model.SessionStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.*;
import java.util.zip.*;

/**
 * 文件存储实现
 * 使用ZIP压缩存储会话数据
 */
@Slf4j
public class FileStorage implements LongTermStorage {

    private static final String DEFAULT_SESSIONS_DIR = ".aicode/memory/sessions";
    private final String sessionsDir;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FileStorage() {
        this.sessionsDir = DEFAULT_SESSIONS_DIR;
        initDirectory(sessionsDir);
    }

    public FileStorage(String basePath) {
        this.sessionsDir = Path.of(basePath).resolve("sessions").toString();
        initDirectory(sessionsDir);
    }

    private void initDirectory(String dirPath) {
        try {
            Path dir = Path.of(dirPath);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
                log.info("Created sessions directory: {}", dirPath);
            }
        } catch (IOException e) {
            throw new StorageException("Failed to create sessions directory", e);
        }
    }

    @Override
    public void archiveSession(Session session) {
        String zipPath = getZipPath(session.getSessionId());

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath))) {
            // 写入会话元数据
            Map<String, Object> sessionData = new LinkedHashMap<>();
            sessionData.put("sessionId", session.getSessionId());
            sessionData.put("name", session.getName());
            sessionData.put("createdAt", session.getCreatedAt().toString());
            sessionData.put("archivedAt", Instant.now().toString());
            sessionData.put("status", SessionStatus.ARCHIVED.name());
            sessionData.put("metadata", session.getMetadata());

            byte[] sessionJson = objectMapper.writeValueAsBytes(sessionData);
            ZipEntry sessionEntry = new ZipEntry("session.json");
            zos.putNextEntry(sessionEntry);
            zos.write(sessionJson);
            zos.closeEntry();

            // 写入消息列表
            List<Map<String, Object>> messageRecords = session.getMessages().stream()
                .map(this::convertMessageToRecord)
                .collect(Collectors.toList());

            byte[] messagesJson = objectMapper.writeValueAsBytes(messageRecords);
            ZipEntry messagesEntry = new ZipEntry("messages.json");
            zos.putNextEntry(messagesEntry);
            zos.write(messagesJson);
            zos.closeEntry();

            log.debug("Archived session to: {}", zipPath);

        } catch (IOException e) {
            throw new StorageException("Failed to archive session: " + session.getSessionId(), e);
        }
    }

    @Override
    public Session restoreSession(String sessionId) {
        String zipPath = getZipPath(sessionId);

        if (!Files.exists(Path.of(zipPath))) {
            log.warn("Session not found: {}", sessionId);
            return null;
        }

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipPath))) {
            Map<String, Object> sessionData = null;
            List<Message> messages = null;

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                byte[] data = zis.readAllBytes();

                if ("session.json".equals(entry.getName())) {
                    sessionData = objectMapper.readValue(data, Map.class);
                } else if ("messages.json".equals(entry.getName())) {
                    List<Map<String, Object>> messageRecords = objectMapper.readValue(data, List.class);
                    messages = messageRecords.stream()
                        .map(this::convertRecordToMessage)
                        .collect(Collectors.toList());
                }
                zis.closeEntry();
            }

            if (sessionData == null) {
                return null;
            }

            return buildSession(sessionData, messages);

        } catch (IOException e) {
            throw new StorageException("Failed to restore session: " + sessionId, e);
        }
    }

    @Override
    public List<String> listArchivedSessions() {
        Path sessionsDirPath = Path.of(sessionsDir);
        if (!Files.exists(sessionsDirPath)) {
            return List.of();
        }

        try (Stream<Path> files = Files.list(sessionsDirPath)) {
            return files
                .filter(p -> p.toString().endsWith(".zip"))
                .map(p -> p.getFileName().toString().replace(".zip", ""))
                .sorted()
                .collect(Collectors.toList());
        } catch (IOException e) {
            throw new StorageException("Failed to list archived sessions", e);
        }
    }

    @Override
    public void deleteSession(String sessionId) {
        String zipPath = getZipPath(sessionId);
        try {
            Files.deleteIfExists(Path.of(zipPath));
            log.info("Deleted archived session: {}", sessionId);
        } catch (IOException e) {
            throw new StorageException("Failed to delete session: " + sessionId, e);
        }
    }

    private String getZipPath(String sessionId) {
        return sessionsDir + "/" + sessionId + ".zip";
    }

    private Map<String, Object> convertMessageToRecord(Message message) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("messageId", message.getMessageId());
        record.put("role", message.getRole().name());
        record.put("content", message.getContent());
        record.put("timestamp", message.getTimestamp().toString());
        record.put("metadata", message.getMetadata());
        return record;
    }

    private Message convertRecordToMessage(Map<String, Object> record) {
        return Message.builder()
            .messageId((String) record.get("messageId"))
            .role(com.example.management.model.Role.valueOf((String) record.get("role")))
            .content((String) record.get("content"))
            .timestamp(Instant.parse((String) record.get("timestamp")))
            .metadata((Map<String, Object>) record.get("metadata"))
            .build();
    }

    private Session buildSession(Map<String, Object> data, List<Message> messages) {
        return Session.builder()
            .sessionId((String) data.get("sessionId"))
            .name((String) data.get("name"))
            .createdAt(Instant.parse((String) data.get("createdAt")))
            .status(SessionStatus.ARCHIVED)
            .messages(messages != null ? messages : new ArrayList<>())
            .metadata((Map<String, Object>) data.getOrDefault("metadata", new HashMap<>()))
            .build();
    }
}
