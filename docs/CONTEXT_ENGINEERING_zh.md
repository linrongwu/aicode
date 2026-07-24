[English Version](CONTEXT_ENGINEERING.md)

# 上下文工程（Context Engineering）

## 概述

上下文系统管理对话历史、消息类型和 Token 计数。它提供了一个 `ContextManager`，存储会话级别的上下文，以及一个 `TokenCounter`，用于估算 Token 使用量以进行预算管理。上下文按会话构建，用于构造发送给 LLM 的消息列表。

## 组件

```
┌──────────────────────────────────────────────────────┐
│                  ContextManager                       │
│  contexts: ConcurrentHashMap<String, Context>        │
│                                                      │
│  createContext(sessionId, type)                      │
│  getOrCreateBySessionId(sessionId, type)             │
│  getContext(contextId)                               │
│  addMessage(contextId, message)                      │
│  removeContext(contextId)                            │
│  clearContexts()                                     │
├──────────────────────────────────────────────────────┤
│                    Context                            │
│  id: UUID                                            │
│  sessionId: String                                   │
│  type: ContextType                                   │
│  messages: List<Message>                             │
│  metadata: Map<String, Object>                      │
│  variables: Map<String, String>                     │
│                                                      │
│  addMessage(message)                                 │
│  getRecentMessages(count) → 最近 N 条消息            │
│  setVariable(key, value)                             │
├──────────────────────────────────────────────────────┤
│                    Message                            │
│  id: UUID                                            │
│  type: MessageType {USER, ASSISTANT, SYSTEM,         │
│                      TOOL_CALL, TOOL_RESULT}         │
│  content: String                                     │
│  sessionId: String                                   │
│  timestamp: Instant                                  │
│  metadata: Map<String, Object>                      │
├──────────────────────────────────────────────────────┤
│                  TokenCounter                         │
│  CHARS_PER_TOKEN_EN = 4.0                            │
│  CHARS_PER_TOKEN_CN = 1.5                            │
│                                                      │
│  countTokens(text) → int                             │
│  countMessages(messages) → int                       │
│  pruneToBudget(messages, maxTokens, ...) → List<T>  │
└──────────────────────────────────────────────────────┘
```

## 上下文类型

```java
public enum ContextType {
    SESSION,   // 每会话对话上下文
    PROJECT,   // 项目级上下文
    HISTORY,   // 历史上下文
    CODE,      // 代码特定上下文
    TASK       // 任务特定上下文
}
```

## 消息类型

```java
public enum MessageType {
    USER,        // 用户输入
    ASSISTANT,   // LLM 响应
    SYSTEM,      // 系统指令
    TOOL_CALL,   // 工具调用请求
    TOOL_RESULT  // 工具执行结果
}
```

## 上下文构建流程

```
用户发送消息
    │
    ▼
MessageHandler.processUserMessage(sessionId, content)
    │
    ├──► ContextManager.getOrCreateBySessionId(sessionId, SESSION)
    │       │
    │       ├──► contexts.values().stream()
    │       │       .filter(c -> sessionId.equals(c.getSessionId()))
    │       │       .findFirst()
    │       │       .orElseGet(() -> createContext(sessionId, type))
    │       │
    │       └──► 返回 Context
    │
    ├──► new Message(USER, content, sessionId)
    │
    └──► context.addMessage(userMsg)

ContextManager.getOrCreateBySessionId()
    │
    ▼
MessageHandler.buildContextSummary(sessionId, maxMessages=10)
    │
    ├──► context.getRecentMessages(10)
    │       │
    │       ▼
    │   List<Message>（最近 10 条消息）
    │
    ├──► 遍历每条消息：
    │       sb.append(msg.getType()).append(": ").append(msg.getContent())
    │
    └──► 返回摘要字符串：
          "USER: Write a sorting algorithm\nASSISTANT: Here is...\n"
```

## Token 计数

### 估算方法

```
┌──────────────────────────────────────────────────┐
│             TokenCounter.countTokens()            │
├──────────────────────────────────────────────────┤
│ 输入: "Hello world 你好世界"                       │
│                                                  │
│ 步骤 1: 分类字符                                  │
│   中文字符: 4  → cnChars = 4                     │
│   英文字符: 11  → enChars = 11                   │
│                                                  │
│ 步骤 2: 估算                                      │
│   cnTokens = ceil(4 / 1.5) = 3                   │
│   enTokens = ceil(11 / 4.0) = 3                  │
│                                                  │
│ 输出: 6 tokens                                   │
└──────────────────────────────────────────────────┘
```

### 消息计数

```java
public static int countMessages(List<ChatMessage> messages) {
    int total = 0;
    for (ChatMessage msg : messages) {
        total += 4;              // 每条消息的固定开销（role + 格式）
        total += countTokens(msg.content());
    }
    return total;
}
```

### Token 裁剪

```
输入消息（token 计数 > 120,000）：
┌─────────────────────────────────────────┐
│ [system]  "You are an AI..."      (500) │
│ [user]    "Write code..."         (200) │
│ [assistant] "Here is..."         (800)  │
│ [user]    "Make it better..."     (150) │
│ [assistant] "Improved..."        (1000) │
│ [user]    "Add error handling..." (180) │
│ [assistant] "With error..."      (1200) │
│ 总计: 4,030 tokens                      │
│ 预算: 100,000 tokens                    │
└─────────────────────────────────────────┘

pruneToBudget(messages, 100000, roleExtractor, contentExtractor)
    │
    │ 策略: 保留系统消息 + 最近的消息
    │
    ▼
┌─────────────────────────────────────────┐
│ [system]  "You are an AI..."      (500) │ ← 始终保留
│ [assistant] "With error..."      (1200) │ ← 最近的消息
│ [user]    "Add error handling..." (180) │
│ ...（较早的消息被移除）                   │
│ 总计: ≤ 100,000 tokens                  │
└─────────────────────────────────────────┘
```

## 上下文如何流向 LLM

```
HarnessOrchestrator.processMessage(sessionId, userMessage)
    │
    ├──► messageHandler.buildContextSummary(sessionId, 10)
    │       → "USER: message1\nASSISTANT: response1\n..."
    │
    ├──► 注入到提示词中作为 {{context}} 变量
    │
    ├──► 构建到 ChatRequest messages 中：
    │       [ChatMessage.system(systemPrompt),
    │        ChatMessage.user(userMessage)]
    │
    ├──► 在工具调用循环中，消息增长：
    │       [system, user, assistant(tool_call), user(tool_results), ...]
    │
    └──► 如果超过 120,000 tokens 则触发 Token 裁剪
```

## 已知限制

1. **仅内存存储** — 上下文存储在 `ConcurrentHashMap` 中，重启后丢失
2. **无会话持久化** — Context 对象不会序列化到磁盘
3. **简化的 Token 计数** — 约 85-90% 准确率；无真正的分词器
4. **无消息去重** — 同一消息可以被添加多次
5. **ContextType 未使用** — `PROJECT`、`HISTORY`、`CODE`、`TASK` 类型已定义但未实现差异化功能
6. **无跨会话上下文** — 每个会话的上下文是隔离的
7. **无上下文压缩** — 旧消息被丢弃，而非摘要化
8. **裁剪是贪心的** — 保留最近的消息；可能丢失重要的早期上下文
9. **无元数据索引** — 消息元数据已存储但不可查询
10. **变量映射未使用** — `Context.variables` 已定义但实际从未读取
