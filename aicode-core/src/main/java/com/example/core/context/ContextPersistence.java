package com.example.core.context;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 上下文持久化管理器
 *
 * 功能：
 * 1. 后台定时器每秒同步内存上下文到磁盘
 * 2. 故障恢复：启动时从磁盘加载上次保存的上下文
 * 3. 原子写入：先写临时文件再重命名，防止写入中断导致数据损坏
 *
 * 存储位置：~/.aicode/contexts/
 * 文件格式：JSON（每个 sessionId 一个文件）
 */
public class ContextPersistence {

    private static final String DEFAULT_DIR = System.getProperty("user.home") + "/.aicode/contexts";
    private static final long SYNC_INTERVAL_SECONDS = 1;

    private final Path storageDir;
    private final ObjectMapper objectMapper;
    private final ScheduledExecutorService scheduler;

    // 内存中的上下文快照（由 ContextManager 定期同步）
    private final ConcurrentHashMap<String, ContextSnapshot> snapshots = new ConcurrentHashMap<>();
    private volatile boolean dirty = false;

    /**
     * 上下文快照（可序列化）
     */
    public record ContextSnapshot(
        String sessionId,
        String type,
        List<MessageSnapshot> messages,
        Map<String, String> variables
    ) {}

    public record MessageSnapshot(
        String id,
        String type,
        String content,
        String sessionId,
        String timestamp
    ) {}

    public ContextPersistence() {
        this(DEFAULT_DIR);
    }

    public ContextPersistence(String dir) {
        this.storageDir = Path.of(dir);
        this.objectMapper = new ObjectMapper();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "context-persistence");
            t.setDaemon(true);
            return t;
        });

        initDirectory();
        startSyncTimer();
    }

    /**
     * 保存上下文快照（由 ContextManager 调用）
     */
    public void saveSnapshot(String sessionId, ContextSnapshot snapshot) {
        snapshots.put(sessionId, snapshot);
        dirty = true;
    }

    /**
     * 获取快照
     */
    public ContextSnapshot getSnapshot(String sessionId) {
        return snapshots.get(sessionId);
    }

    /**
     * 获取所有快照
     */
    public Map<String, ContextSnapshot> getAllSnapshots() {
        return Map.copyOf(snapshots);
    }

    /**
     * 故障恢复：从磁盘加载所有上下文
     */
    public void recover() {
        if (!Files.exists(storageDir)) return;

        try (var files = Files.list(storageDir)) {
            files.filter(p -> p.toString().endsWith(".json"))
                 .forEach(this::loadFile);
        } catch (IOException e) {
            System.err.println("Context recovery failed: " + e.getMessage());
        }
    }

    /**
     * 手动同步到磁盘
     */
    public void sync() {
        if (!dirty) return;

        for (var entry : snapshots.entrySet()) {
            persistSnapshot(entry.getKey(), entry.getValue());
        }
        dirty = false;
    }

    /**
     * 删除某个会话的持久化数据
     */
    public void delete(String sessionId) {
        snapshots.remove(sessionId);
        try {
            Files.deleteIfExists(storageDir.resolve(sessionId + ".json"));
        } catch (IOException e) {
            // ignore
        }
    }

    /**
     * 关闭定时器
     */
    public void shutdown() {
        sync(); // 最后同步一次
        scheduler.shutdown();
    }

    // ========== 内部方法 ==========

    private void startSyncTimer() {
        scheduler.scheduleWithFixedDelay(this::sync, SYNC_INTERVAL_SECONDS, SYNC_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void initDirectory() {
        try {
            Files.createDirectories(storageDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create context storage directory", e);
        }
    }

    private void loadFile(Path filePath) {
        try {
            byte[] data = Files.readAllBytes(filePath);
            ContextSnapshot snapshot = objectMapper.readValue(data, new TypeReference<>() {});
            snapshots.put(snapshot.sessionId(), snapshot);
        } catch (IOException e) {
            // 跳过损坏的文件
        }
    }

    private void persistSnapshot(String sessionId, ContextSnapshot snapshot) {
        Path target = storageDir.resolve(sessionId + ".json");
        Path temp = storageDir.resolve(sessionId + ".tmp");

        try {
            // 原子写入：先写临时文件再重命名
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), snapshot);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            // 回滚临时文件
            try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
        }
    }
}
