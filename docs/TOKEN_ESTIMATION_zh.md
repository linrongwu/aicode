[English Version](TOKEN_ESTIMATION.md)

# Token 估算算法分析

## 当前实现

`TokenCounter` 使用简化的字符级估算：

| 语言 | 规则 | 示例 |
|------|------|------|
| 英文 | 约 4 字符 = 1 token | "hello world"（11 字符）约 3 tokens |
| 中文 | 约 1.5 字符 = 1 token | "你好世界"（4 字符）约 3 tokens |

准确率：英文约 85-90%，中文约 80-85%。

**优点：** 零依赖、O(n) 复杂度、确定性结果、足以用于上下文裁剪决策。

**缺点：** 忽略特殊 token、无 BPE 逻辑、无模型校准。

## 生产级替代方案

### 1. tiktoken（OpenAI）

OpenAI 官方分词器。基于 BPE，对 GPT 模型精确匹配。

```java
// 依赖: com.knuddels:jtokkit
EncodingRegistry registry = Encodings.newDefaultEncodingRegistry();
Encoding encoding = registry.getEncoding(EncodingType.CL100K_BASE);
int tokens = encoding.encode(text).size();
```

准确率：GPT-4/3.5 约 99%。局限：模型特定，非通用。

### 2. SentencePiece（Google）

用于 PaLM、LLaMA 等的子词分词。

准确率：支持的模型约 95%+。需要模型特定的词表文件。

### 3. HuggingFace Tokenizers

Rust 后端，支持 100+ 分词器。通过 JNI 提供 Java 绑定。

准确率：取决于加载的分词器。多模型场景下最准确。

### 4. 字符级 + 校准

当前方案的增强版：

- 分别统计代码 token（关键字、标识符、运算符）
- 应用基于真实 token 计数的语言特定乘数
- 通过实际 API 响应校准

## 建议

对于当前项目：

- **当前方案已足够**用于上下文管理（裁剪决策）
- **升级路径**：为 GPT 模型添加 tiktoken，为 LLaMA 添加 SentencePiece
- **优先级**：低 — 当前准确率满足使用场景
