[中文版本](TOKEN_ESTIMATION_zh.md)

# Token Estimation Algorithm Analysis

## Current Implementation

TokenCounter uses simplified character-level estimation:

| Language | Rule | Example |
|----------|------|---------|
| English | ~4 chars = 1 token | "hello world" (11 chars) ~ 3 tokens |
| Chinese | ~1.5 chars = 1 token | (4 chars) ~ 3 tokens |

Accuracy: English ~85-90%, Chinese ~80-85%.

**Advantages:** Zero deps, O(n), deterministic, sufficient for context pruning.

**Disadvantages:** Ignores special tokens, no BPE logic, no per-model calibration.

## Production-Grade Alternatives

### 1. tiktoken (OpenAI)

OpenAI's official tokenizer. BPE-based, exact for GPT models.

```java
// Requires: com.knuddels:jtokkit
EncodingRegistry registry = Encodings.newDefaultEncodingRegistry();
Encoding encoding = registry.getEncoding(EncodingType.CL100K_BASE);
int tokens = encoding.encode(text).size();
```

Accuracy: ~99% for GPT-4/3.5. Limitation: model-specific, not universal.

### 2. SentencePiece (Google)

Subword tokenization used by PaLM, LLaMA, etc.

Accuracy: ~95%+ for supported models. Requires model-specific vocabulary files.

### 3. HuggingFace Tokenizers

Rust-backed, supports 100+ tokenizers. Java bindings via JNI.

Accuracy: Depends on loaded tokenizer. Most accurate option for multi-model.

### 4. Character-based with calibration

Enhanced version of our current approach:

- Count code tokens separately (keywords, identifiers, operators)
- Apply language-specific multipliers from real token counts
- Calibrate against actual API responses

## Recommendation

For our project:
- **Current approach is sufficient** for context management (pruning decisions)
- **Upgrade path**: Add tiktoken for GPT models, SentencePiece for LLaMA
- **Priority**: Low — current accuracy is adequate for the use case
