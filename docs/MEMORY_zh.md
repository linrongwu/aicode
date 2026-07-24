[English Version](MEMORY.md)

# 记忆系统（Memory System）

## 概述

AI Code Agent 中的记忆系统实现了三层架构：短期记忆（内存 HashMap）、长期文件存储（ZIP 压缩的会话归档）和长期向量存储（内存余弦相似度搜索）。它通过自定义嵌入服务（Embedding Service）提供语义搜索能力，该服务使用词级 n-gram + SHA-256 哈希进行伪向量生成。

## 架构

```
┌─────────────────────────────────────────────────────────────┐
│                     MemoryManager                           │
│  MemoryManagerImpl                                          │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │            短期记忆（第 1 层）                        │    │
│  │  ConcurrentHashMap<String, Object>                   │    │
│  │  saveShortTerm(key, value)                           │    │
│  │  getShortTerm(key) → Object                          │    │
│  │  clearShortTerm()                                    │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │         长期文件存储（第 2 层）                       │    │
│  │  FileStorage (LongTermStorage)                       │    │
│  │  位置: .aicode/memory/sessions/                      │    │
│  │  格式: ZIP 归档（session.json + messages.json）      │    │
│  │                                                      │    │
│  │  archiveSession(session)                             │    │
│  │  restoreSession(sessionId) → Session                 │    │
│  │  listArchivedSessions() → List<String>               │    │
│  │  deleteSession(sessionId)                            │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │        长期向量存储（第 3 层）                        │    │
│  │  InMemoryVectorStorage (VectorStorage)               │    │
│  │  EmbeddingService: SimpleEmbeddingService            │    │
│  │                                                      │    │
│  │  save(sessionId, message)                            │    │
│  │  saveBatch(sessionId, messages)                      │    │
│  │  searchSimilar(query, topK) → List<Message>          │    │
│  │  searchBySession(sessionId, limit) → List<Message>   │    │
│  │  deleteBySession(sessionId)                          │    │
│  │  count() → long                                     │    │
│  └─────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────┘
```

## 三层记忆架构

```
┌─────────────────────────────────────────────────────────────┐
│ 第 1 层: 短期记忆（内存）                                    │
│                                                              │
│   存储: ConcurrentHashMap<String, Object>                    │
│   生命周期: 直到 JVM 重启或 clearShortTerm()                  │
│   用途: 临时变量、会话状态                                    │
│                                                              │
│   ┌──────────┬──────────────────────────┐                   │
│   │  Key     │  Value                   │                   │
│   ├──────────┼──────────────────────────┤                   │
│   │ "user"   │ "current_user_obj"       │                   │
│   │ "cache"  │ {"key": "value"}         │                   │
│   └──────────┴──────────────────────────┘                   │
├─────────────────────────────────────────────────────────────┤
│ 第 2 层: 长期文件存储（ZIP 归档）                             │
│                                                              │
│   存储: .aicode/memory/sessions/{sessionId}.zip              │
│   格式:                                                      │
│     session.json  → {sessionId, name, createdAt, status}    │
│     messages.json → [{messageId, role, content, timestamp}]  │
│                                                              │
│   ┌─────────────────────────────────────────┐               │
│   │  .aicode/memory/sessions/               │               │
│   │  ├── abc-123.zip                        │               │
│   │  │   ├── session.json                   │               │
│   │  │   └── messages.json                  │               │
│   │  ├── def-456.zip                        │               │
│   │  │   ├── session.json                   │               │
│   │  │   └── messages.json                  │               │
│   │  └── ...                                │               │
│   └─────────────────────────────────────────┘               │
├─────────────────────────────────────────────────────────────┤
│ 第 3 层: 长期向量存储（内存向量）                             │
│                                                              │
│   存储: ConcurrentHashMap<String, VectorRecord>              │
│   嵌入: SimpleEmbeddingService（384 维）                     │
│   搜索: 暴力余弦相似度                                       │
│                                                              │
│   VectorRecord {                                             │
│     recordId: UUID                                           │
│     sessionId: String                                        │
│     messageId: String                                        │
│     content: String                                          │
│     embedding: List<Float>（384 维）                         │
│     role: Role                                               │
│     timestamp: Instant                                       │
│   }                                                          │
└─────────────────────────────────────────────────────────────┘
```

## 嵌入服务（Embedding Service）

```
SimpleEmbeddingService
    │
    ├──► 维度: 384
    │
    ├──► embed(text) → List<Float>
    │       │
    │       ├──► 检查缓存
    │       ├──► generateEmbedding(text)
    │       │       │
    │       │       ├──► 分词: 按空白/标点分割
    │       │       ├──► 过滤: 移除停用词、长度 < 2
    │       │       ├──► 词频统计: 计算每个词出现次数
    │       │       ├──► 提取 bigrams: word_i + "_" + word_{i+1}
    │       │       ├──► 对每个词/bigram:
    │       │       │       ├──► SHA-256 哈希
    │       │       │       ├──► 将哈希字节映射到向量值
    │       │       │       └──► 使用 TF 权重累加
    │       │       └──► 归一化向量
    │       │
    │       └──► 返回 384 维向量
    │
    ├──► cosineSimilarity(vec1, vec2) → float
    │       │
    │       ├──► dotProduct = Σ(vec1[i] * vec2[i])
    │       ├──► norm1 = sqrt(Σ(vec1[i]²))
    │       ├──► norm2 = sqrt(Σ(vec2[i]²))
    │       └──► return dotProduct / (norm1 * norm2)
    │
    └──► embedBatch(texts) → List<List<Float>>
            └──► texts.stream().map(this::embed)
```

## 向量搜索流程

```
searchSimilar("binary search algorithm", topK=5)
    │
    ▼
步骤 1: 嵌入查询
    queryEmbedding = embeddingService.embed("binary search algorithm")
    │
    │ "binary search algorithm"
    │   → 分词: ["binary", "search", "algorithm"]
    │   → 过滤停用词: ["binary", "search", "algorithm"]
    │   → 词频: {binary:1, search:1, algorithm:1}
    │   → bigrams: ["binary_search", "search_algorithm"]
    │   → 哈希每个 → 累加 → 归一化
    │   → 384 维向量
    │
    ▼
步骤 2: 对所有记录评分
    records.values().stream()
        .filter(r -> r.embedding != null)
        .map(r -> ScoredRecord(r, cosineSimilarity(queryEmbedding, r.embedding)))
    │
    ▼
步骤 3: 按分数降序排序
    .sorted(Comparator.comparingDouble(ScoredRecord::score).reversed())
    │
    ▼
步骤 4: 取前 topK 个
    .limit(5)
    │
    ▼
步骤 5: 转换为 Message
    .map(sr -> convertToMessage(sr.record()))
    │
    ▼
返回: List<Message>，包含最相似的 5 条消息
```

## 文件存储流程

```
archiveSession(session)
    │
    ▼
ZIPOutputStream → {sessionId}.zip
    │
    ├──► 条目 1: session.json
    │       {sessionId, name, createdAt, archivedAt, status, metadata}
    │
    └──► 条目 2: messages.json
            [{messageId, role, content, timestamp, metadata}, ...]

restoreSession(sessionId)
    │
    ▼
ZIPInputStream → {sessionId}.zip
    │
    ├──► 读取 session.json → Map
    ├──► 读取 messages.json → List<Map>
    │
    └──► buildSession(data, messages) → Session
```

## 记忆集成

```
用户发送消息
    │
    ▼
CommandProcessor.handleMessage()
    │
    ├──► sessionManager.addMessageToHistory(userMessage)
    │       │
    │       ├──► session.messages.add(message)
    │       └──► memoryManager.saveToVector(sessionId, message)
    │               │
    │               └──► vectorStorage.save(sessionId, message)
    │                       │
    │                       ├──► embeddingService.embed(content)
    │                       └──► records.put(recordId, VectorRecord)
    │
    ├──► harnessOrchestrator.processMessage()
    │
    └──► sessionManager.addMessageToHistory(aiMessage)
            │
            └──► memoryManager.saveToVector(sessionId, aiMessage)

searchSimilar(query, topK)
    │
    ▼
memoryManager.searchSimilar(query, topK)
    │
    └──► vectorStorage.searchSimilar(query, topK)
            │
            └──► 嵌入查询 → 评分所有 → 排序 → 返回 topK
```

## 已知限制

1. **无持久化向量存储** — `InMemoryVectorStorage` 重启后丢失所有数据
2. **伪嵌入质量** — SHA-256 哈希无法捕获语义含义
3. **无真正的 NLP** — 分词基于空白；无词形还原或词干提取
4. **停用词仅支持英文** — 中文文本不处理停用词过滤
5. **桶索引优化** — 使用 64 桶索引加速相似度搜索；生产环境应使用 HNSW/IVF 索引
6. **无向量降维** — 384 维以完整浮点数组存储
7. **无嵌入模型集成** — 可以使用 OpenAI ada-002 或本地 MiniLM
8. **FileStorage 使用 ZIP** — 不适合频繁更新；归档时完全重写
9. **无增量向量更新** — 每条消息创建新记录；无去重
10. **会话删除时不清除记忆** — 向量记录仅在显式删除时清理
11. **无跨会话搜索** — `searchSimilar` 搜索所有记录；无会话隔离选项
12. **缓存无限增长** — `SimpleEmbeddingService.cache` 从不淘汰条目
