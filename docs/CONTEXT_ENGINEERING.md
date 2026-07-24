[中文版本](CONTEXT_ENGINEERING_zh.md)

# Context Engineering

## Overview

The context system manages conversation history, message types, and token counting. It provides a `ContextManager` that stores session-scoped contexts, and a `TokenCounter` that estimates token usage for budget management. Context is built per-session and used to construct the message list sent to the LLM.

## Components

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
│  getRecentMessages(count) → last N messages          │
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

## Context Types

```java
public enum ContextType {
    SESSION,   // Per-session conversation context
    PROJECT,   // Project-wide context
    HISTORY,   // Historical context
    CODE,      // Code-specific context
    TASK       // Task-specific context
}
```

## Message Types

```java
public enum MessageType {
    USER,        // User input
    ASSISTANT,   // LLM response
    SYSTEM,      // System instructions
    TOOL_CALL,   // Tool invocation request
    TOOL_RESULT  // Tool execution result
}
```

## Context Building Flow

```
User sends message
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
    │       └──► returns Context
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
    │   List<Message> (last 10 messages)
    │
    ├──► For each message:
    │       sb.append(msg.getType()).append(": ").append(msg.getContent())
    │
    └──► Returns summary string:
          "USER: Write a sorting algorithm\nASSISTANT: Here is...\n"
```

## Token Counting

### Estimation Method

```
┌──────────────────────────────────────────────────┐
│             TokenCounter.countTokens()            │
├──────────────────────────────────────────────────┤
│ Input: "Hello world 你好世界"                      │
│                                                  │
│ Step 1: Classify characters                       │
│   Han chars: 4  → cnChars = 4                    │
│   EN chars: 11  → enChars = 11                   │
│                                                  │
│ Step 2: Estimate                                  │
│   cnTokens = ceil(4 / 1.5) = 3                   │
│   enTokens = ceil(11 / 4.0) = 3                  │
│                                                  │
│ Output: 6 tokens                                 │
└──────────────────────────────────────────────────┘
```

### Message Counting

```java
public static int countMessages(List<ChatMessage> messages) {
    int total = 0;
    for (ChatMessage msg : messages) {
        total += 4;              // Fixed overhead per message (role + format)
        total += countTokens(msg.content());
    }
    return total;
}
```

### Token Pruning

```
Input messages (token count > 80,000):
┌─────────────────────────────────────────┐
│ [system]  "You are an AI..."      (500) │
│ [user]    "Write code..."         (200) │
│ [assistant] "Here is..."         (800)  │
│ [user]    "Make it better..."     (150) │
│ [assistant] "Improved..."        (1000) │
│ [user]    "Add error handling..." (180) │
│ [assistant] "With error..."      (1200) │
│ Total: 4,030 tokens                    │
│ Budget: 100,000 tokens                 │
└─────────────────────────────────────────┘

pruneToBudget(messages, 100000, roleExtractor, contentExtractor)
    │
    │ Strategy: Keep system message + most recent messages
    │
    ▼
┌─────────────────────────────────────────┐
│ [system]  "You are an AI..."      (500) │ ← Always kept
│ [assistant] "With error..."      (1200) │ ← Most recent
│ [user]    "Add error handling..." (180) │
│ ... (older messages removed)            │
│ Total: ≤ 100,000 tokens                │
└─────────────────────────────────────────┘
```

## How Context Flows to LLM

```
HarnessOrchestrator.processMessage(sessionId, userMessage)
    │
    ├──► messageHandler.buildContextSummary(sessionId, 10)
    │       → "USER: message1\nASSISTANT: response1\n..."
    │
    ├──► Injected into prompt as {{context}} variable
    │
    ├──► Built into ChatRequest messages:
    │       [ChatMessage.system(systemPrompt),
    │        ChatMessage.user(userMessage)]
    │
    ├──► During tool-call loop, messages grow:
    │       [system, user, assistant(tool_call), user(tool_results), ...]
    │
    └──► Summarization + pruning triggered if > 80,000 tokens
```

## Known Limitations

1. **Periodic persistence** - `ContextPersistence` syncs to disk every 1 second; up to 1 second of data may be lost on crash
2. **Simplified token counting** - ~85-90% accuracy; no real tokenizer (see TOKEN_ESTIMATION.md)
3. **No message deduplication** - Same message can be added multiple times
4. **ContextType unused** - `PROJECT`, `HISTORY`, `CODE`, `TASK` types defined but not implemented differently
5. **No cross-session context** - Each session's context is isolated
6. **L2 summarization** - Old messages are compressed via LLM before pruning (costs 1 API call per cycle)
8. **Pruning is greedy** - Keeps most recent messages; may lose important early context
9. **No metadata indexing** - Message metadata is stored but not queryable
10. **Variable map unused** - `Context.variables` is defined but never read in practice
