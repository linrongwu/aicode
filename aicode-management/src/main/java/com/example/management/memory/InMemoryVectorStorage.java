package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Role;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * 内存向量存储实现
 *
 * 优化策略：
 * 1. 会话索引：Map<sessionId, Set<recordId>> → 按会话查询 O(1) 预过滤
 * 2. 桶索引：将向量按哈希分桶，相似搜索只比较同桶/相邻桶 → 避免全量扫描
 * 3. 写入时自动建立索引
 *
 * 生产环境应替换为 ChromaDB / Milvus / Qdrant 等向量数据库
 */
@Slf4j
public class InMemoryVectorStorage implements VectorStorage {

    private static final int NUM_BUCKETS = 64;

    private final Map<String, VectorRecord> records = new ConcurrentHashMap<>();
    private final EmbeddingService embeddingService;

    // 会话索引：sessionId → recordId 集合
    private final Map<String, Set<String>> sessionIndex = new ConcurrentHashMap<>();

    // 桶索引：bucketId → recordId 集合（用于加速相似度搜索）
    private final Map<Integer, Set<String>> bucketIndex = new ConcurrentHashMap<>();

    public InMemoryVectorStorage(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @Override
    public void save(String sessionId, Message message) {
        String recordId = UUID.randomUUID().toString();

        List<Float> embedding = message.getEmbedding();
        if (embedding == null || embedding.isEmpty()) {
            embedding = embeddingService.embed(message.getContent());
        }

        VectorRecord record = VectorRecord.builder()
            .recordId(recordId)
            .sessionId(sessionId)
            .messageId(message.getMessageId())
            .content(message.getContent())
            .embedding(embedding)
            .role(message.getRole())
            .timestamp(message.getTimestamp())
            .build();

        records.put(recordId, record);

        // 更新会话索引
        sessionIndex.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet()).add(recordId);

        // 更新桶索引
        int bucket = computeBucket(embedding);
        bucketIndex.computeIfAbsent(bucket, k -> ConcurrentHashMap.newKeySet()).add(recordId);

        log.debug("Saved vector record: {} (bucket={})", recordId, bucket);
    }

    @Override
    public void saveBatch(String sessionId, List<Message> messages) {
        for (Message message : messages) {
            save(sessionId, message);
        }
        log.info("Batch saved {} vector records", messages.size());
    }

    @Override
    public List<Message> searchSimilar(String query, int topK) {
        List<Float> queryEmbedding = embeddingService.embed(query);
        int queryBucket = computeBucket(queryEmbedding);

        // 收集候选集：同桶 + 相邻桶（±1）
        Set<String> candidateIds = new HashSet<>();
        for (int offset = -1; offset <= 1; offset++) {
            int bucket = (queryBucket + offset + NUM_BUCKETS) % NUM_BUCKETS;
            Set<String> bucketIds = bucketIndex.get(bucket);
            if (bucketIds != null) {
                candidateIds.addAll(bucketIds);
            }
        }

        // 如果桶索引为空（首次查询或数据量小），回退到全量扫描
        if (candidateIds.isEmpty()) {
            candidateIds = records.keySet();
        }

        // 在候选集中计算余弦相似度
        return candidateIds.stream()
            .map(records::get)
            .filter(Objects::nonNull)
            .filter(r -> r.getEmbedding() != null && !r.getEmbedding().isEmpty())
            .map(r -> new ScoredRecord(r, embeddingService.cosineSimilarity(queryEmbedding, r.getEmbedding())))
            .sorted(Comparator.comparingDouble(ScoredRecord::score).reversed())
            .limit(topK)
            .map(sr -> convertToMessage(sr.record()))
            .collect(Collectors.toList());
    }

    @Override
    public List<Message> searchBySession(String sessionId, int limit) {
        // 使用会话索引快速定位，避免全量扫描
        Set<String> sessionRecordIds = sessionIndex.get(sessionId);
        if (sessionRecordIds == null || sessionRecordIds.isEmpty()) {
            return List.of();
        }

        return sessionRecordIds.stream()
            .map(records::get)
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(VectorRecord::getTimestamp).reversed())
            .limit(limit)
            .map(this::convertToMessage)
            .collect(Collectors.toList());
    }

    @Override
    public void deleteBySession(String sessionId) {
        Set<String> recordIds = sessionIndex.remove(sessionId);
        if (recordIds != null) {
            for (String id : recordIds) {
                VectorRecord removed = records.remove(id);
                if (removed != null && removed.getEmbedding() != null) {
                    int bucket = computeBucket(removed.getEmbedding());
                    Set<String> bucketIds = bucketIndex.get(bucket);
                    if (bucketIds != null) bucketIds.remove(id);
                }
            }
        }
        log.info("Deleted vector records for session: {}", sessionId);
    }

    @Override
    public long count() {
        return records.size();
    }

    /**
     * 计算向量的桶编号
     * 使用向量前几个维度的哈希值分桶
     */
    private int computeBucket(List<Float> embedding) {
        if (embedding == null || embedding.size() < 4) return 0;
        int hash = Float.floatToIntBits(embedding.get(0)) * 31
                 + Float.floatToIntBits(embedding.get(1)) * 31
                 + Float.floatToIntBits(embedding.get(2));
        return (hash & 0x7FFFFFFF) % NUM_BUCKETS;
    }

    private Message convertToMessage(VectorRecord record) {
        return Message.builder()
            .messageId(record.getMessageId())
            .role(record.getRole())
            .content(record.getContent())
            .timestamp(record.getTimestamp())
            .build();
    }

    private record ScoredRecord(VectorRecord record, double score) {}

    @lombok.Data
    @lombok.Builder
    private static class VectorRecord {
        private String recordId;
        private String sessionId;
        private String messageId;
        private String content;
        private List<Float> embedding;
        private Role role;
        private java.time.Instant timestamp;
    }
}
