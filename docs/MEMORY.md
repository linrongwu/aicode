[中文版本](MEMORY_zh.md)

# Memory System

## Overview

The memory system in AI Code Agent implements a 3-layer architecture: short-term (in-memory HashMap), long-term file (ZIP-compressed session archives), and long-term vector (in-memory cosine similarity search). It provides semantic search capabilities via a custom embedding service that uses word-level n-gram + SHA-256 hashing for pseudo-vector generation.

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     MemoryManager                           │
│  MemoryManagerImpl                                          │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │            Short-Term Memory (Layer 1)               │    │
│  │  ConcurrentHashMap<String, Object>                   │    │
│  │  saveShortTerm(key, value)                           │    │
│  │  getShortTerm(key) → Object                          │    │
│  │  clearShortTerm()                                    │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │         Long-Term File Storage (Layer 2)             │    │
│  │  FileStorage (LongTermStorage)                       │    │
│  │  Location: .aicode/memory/sessions/                  │    │
│  │  Format: ZIP archives (session.json + messages.json) │    │
│  │                                                      │    │
│  │  archiveSession(session)                             │    │
│  │  restoreSession(sessionId) → Session                 │    │
│  │  listArchivedSessions() → List<String>               │    │
│  │  deleteSession(sessionId)                            │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │        Long-Term Vector Storage (Layer 3)            │    │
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

## 3-Layer Memory Architecture

```
┌─────────────────────────────────────────────────────────────┐
│ Layer 1: Short-Term Memory (In-Memory)                      │
│                                                              │
│   Storage: ConcurrentHashMap<String, Object>                 │
│   Lifetime: Until JVM restart or clearShortTerm()            │
│   Use case: Temporary variables, session state               │
│                                                              │
│   ┌──────────┬──────────────────────────┐                   │
│   │  Key     │  Value                   │                   │
│   ├──────────┼──────────────────────────┤                   │
│   │ "user"   │ "current_user_obj"       │                   │
│   │ "cache"  │ {"key": "value"}         │                   │
│   └──────────┴──────────────────────────┘                   │
├─────────────────────────────────────────────────────────────┤
│ Layer 2: Long-Term File Storage (ZIP Archives)               │
│                                                              │
│   Storage: .aicode/memory/sessions/{sessionId}.zip           │
│   Format:                                                    │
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
│ Layer 3: Long-Term Vector Storage (In-Memory Vectors)        │
│                                                              │
│   Storage: ConcurrentHashMap<String, VectorRecord>           │
│   Embedding: SimpleEmbeddingService (384-dim)                │
│   Search: Brute-force cosine similarity                      │
│                                                              │
│   VectorRecord {                                             │
│     recordId: UUID                                           │
│     sessionId: String                                        │
│     messageId: String                                        │
│     content: String                                          │
│     embedding: List<Float> (384 dimensions)                  │
│     role: Role                                               │
│     timestamp: Instant                                       │
│   }                                                          │
└─────────────────────────────────────────────────────────────┘
```

## Embedding Service

```
SimpleEmbeddingService
    │
    ├──► Dimension: 384
    │
    ├──► embed(text) → List<Float>
    │       │
    │       ├──► Check cache
    │       ├──► generateEmbedding(text)
    │       │       │
    │       │       ├──► Tokenize: split by whitespace/punctuation
    │       │       ├──► Filter: remove stop words, length < 2
    │       │       ├──► Word frequency: count each word
    │       │       ├──► Extract bigrams: word_i + "_" + word_{i+1}
    │       │       ├──► For each word/bigram:
    │       │       │       ├──► SHA-256 hash
    │       │       │       ├──► Map hash bytes to vector values
    │       │       │       └──► Accumulate with TF weight
    │       │       └──► Normalize vector
    │       │
    │       └──► Returns 384-dim vector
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

## Vector Search Flow

```
searchSimilar("binary search algorithm", topK=5)
    │
    ▼
Step 1: Embed query
    queryEmbedding = embeddingService.embed("binary search algorithm")
    │
    │ "binary search algorithm"
    │   → tokenize: ["binary", "search", "algorithm"]
    │   → filter stop words: ["binary", "search", "algorithm"]
    │   → word freq: {binary:1, search:1, algorithm:1}
    │   → bigrams: ["binary_search", "search_algorithm"]
    │   → hash each → accumulate → normalize
    │   → 384-dim vector
    │
    ▼
Step 2: Score all records
    records.values().stream()
        .filter(r -> r.embedding != null)
        .map(r -> ScoredRecord(r, cosineSimilarity(queryEmbedding, r.embedding)))
    │
    ▼
Step 3: Sort by score descending
    .sorted(Comparator.comparingDouble(ScoredRecord::score).reversed())
    │
    ▼
Step 4: Take topK
    .limit(5)
    │
    ▼
Step 5: Convert to Message
    .map(sr -> convertToMessage(sr.record()))
    │
    ▼
Returns: List<Message> with top 5 most similar messages
```

## File Storage Flow

```
archiveSession(session)
    │
    ▼
ZIPOutputStream → {sessionId}.zip
    │
    ├──► Entry 1: session.json
    │       {sessionId, name, createdAt, archivedAt, status, metadata}
    │
    └──► Entry 2: messages.json
            [{messageId, role, content, timestamp, metadata}, ...]

restoreSession(sessionId)
    │
    ▼
ZIPInputStream → {sessionId}.zip
    │
    ├──► Read session.json → Map
    ├──► Read messages.json → List<Map>
    │
    └──► buildSession(data, messages) → Session
```

## Memory Integration

```
User sends message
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
            └──► Embed query → score all → sort → return topK
```

## Known Limitations

1. **No persistent vector storage** - `InMemoryVectorStorage` loses all data on restart
2. **Pseudo-embedding quality** - SHA-256 hashing doesn't capture semantic meaning
3. **No real NLP** - Tokenization is whitespace-based; no lemmatization or stemming
4. **Stop words are English-only** - Chinese text not handled for stop word removal
5. **Bucket indexing** - Uses 64-bucket indexing for similarity search; production should use HNSW/IVF indexes
6. **No vector dimension reduction** - 384 dims stored as full float arrays
7. **No embedding model integration** - Could use OpenAI ada-002 or local MiniLM
8. **FileStorage uses ZIP** - Not suitable for frequent updates; full rewrite on archive
9. **No incremental vector updates** - Each message creates a new record; no dedup
10. **Memory not cleared on session delete** - Vector records only cleaned on explicit delete
11. **Cross-session search** - `searchSimilar` searches across all sessions by default; `searchBySession` provides session-isolated search
12. **Cache grows unbounded** - `SimpleEmbeddingService.cache` never evicts entries
