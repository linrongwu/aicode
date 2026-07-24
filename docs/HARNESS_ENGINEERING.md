[中文版本](HARNESS_ENGINEERING_zh.md)

# Harness Engineering

## Overview

The Harness layer is the core execution engine of AI Code Agent. It orchestrates the prompt→LLM→tool→feedback loop, manages streaming responses, and coordinates message handling. The `HarnessOrchestrator` is the central class that drives the entire interaction cycle.

## Components

```
┌─────────────────────────────────────────────────────────────┐
│                  HarnessOrchestrator                        │
│                                                             │
│  taskExecutor: TaskExecutor        (async execution)        │
│  messageHandler: MessageHandler    (message management)     │
│  promptManager: PromptManager      (prompt building)        │
│  contextManager: ContextManager    (context storage)        │
│  toolExecutor: ToolExecutor        (tool execution)         │
│  llmClientFactory: LLMClientFactory (LLM routing)          │
│                                                             │
│  currentModel: String = "glm-4-flash"                       │
│  currentStrategy: String = "single"                         │
│  MAX_TOOL_ROUNDS = 10                                       │
│                                                             │
│  processMessage(sessionId, userMessage)                     │
│  processMessageStreaming(sessionId, userMessage, onToken)   │
├─────────────────────────────────────────────────────────────┤
│                    MessageHandler                           │
│  processUserMessage(sessionId, content)                     │
│  buildContextSummary(sessionId, maxMessages)                │
│  saveAssistantMessage(sessionId, content)                   │
├─────────────────────────────────────────────────────────────┤
│                    TaskExecutor                             │
│  executorService: ExecutorService (FixedThreadPool(4))      │
│  executeAsync(task) → CompletableFuture<String>             │
├─────────────────────────────────────────────────────────────┤
│                TokenStreamHandler                           │
│  implements Flow.Subscriber<String>                         │
│  onToken: Consumer<String>                                  │
│  fullResponse: StringBuilder                                │
│  awaitAndGet(timeoutMs) → String                            │
└─────────────────────────────────────────────────────────────┘
```

## Core Loop: Prompt → LLM → Tool → Feedback

```
┌─────────────────────────────────────────────────────────────┐
│                  processMessage() Core Loop                 │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ Step 1: Build Context                               │   │
│  │   MessageHandler.processUserMessage()               │   │
│  │   MessageHandler.buildContextSummary(max=10)        │   │
│  │   ToolExecutor.getRegistry().buildToolDescriptions()│   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ Step 2: Build Prompt                                │   │
│  │   promptVars = {context, tools, user_request,       │   │
│  │                  tool_usage_hint}                    │   │
│  │   systemPrompt = PromptManager.buildPrompt(         │   │
│  │       "system_base", currentStrategy, promptVars)   │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ Step 3: Build Messages                              │   │
│  │   messages = [system(systemPrompt),                 │   │
│  │               user(userMessage)]                     │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ Step 4: Tool-Call Loop (MAX 10 rounds)              │   │
│  │                                                     │   │
│  │   for (round = 0; round < 10; round++) {           │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4a. Token Budget Check                  │    │   │
│  │     │   if tokens > 80,000:                   │    │   │
│  │     │     summarize + prune to 60,000         │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4b. Call LLM                            │    │   │
│  │     │   ChatRequest {model, messages, temp=0.7│    │   │
│  │     │                 maxTokens=4096}          │    │   │
│  │     │   LLMClientFactory.getClientForModel()  │    │   │
│  │     │   LLMClient.chat(request)               │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4c. Check for Tool Calls                │    │   │
│  │     │   if !hasToolCalls(response):           │    │   │
│  │     │     break (final answer)                │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4d. Execute Tools                       │    │   │
│  │     │   toolResults = executeToolCalls(resp)  │    │   │
│  │     │   cleanResponse = stripToolCalls(resp)  │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4e. Feed Results Back                   │    │   │
│  │     │   messages.add(assistant(response))     │    │   │
│  │     │   messages.add(user("Tool results:\n"   │    │   │
│  │     │               + toolResults))            │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │   }                                                │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ Step 5: Save and Return                             │   │
│  │   MessageHandler.saveAssistantMessage(sessionId,    │   │
│  │                                       response)     │   │
│  │   return response                                  │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

## Streaming Flow

```
processMessageStreaming(sessionId, userMessage, onToken)
    │
    │ Same as processMessage() but:
    │
    ├──► ChatRequest.stream = true
    │
    ├──► TokenStreamHandler(onToken)
    │       │
    │       ├──► onSubscribe: request(Long.MAX_VALUE)
    │       ├──► onNext(token): fullResponse.append(token); onToken.accept(token)
    │       ├──► onComplete: completed = true
    │       └──► onError: error = throwable
    │
    ├──► LLMClient.chatStream(request, tokenSubscriber)
    │
    └──► handler.awaitAndGet(120_000)  // Wait up to 2 min
```

## Task Execution

```java
// TaskExecutor wraps CompletableFuture for async operations
public CompletableFuture<String> executeAsync(Supplier<String> task) {
    return CompletableFuture.supplyAsync(task, executorService);
}
// FixedThreadPool(4) - max 4 concurrent tasks
```

## Message Flow Through System

```
User Input ("Write a binary search")
    │
    ▼
MessageHandler.processUserMessage()
    │ Creates Message(type=USER, content="Write a binary search")
    │ Adds to Context.messages
    │
    ▼
MessageHandler.buildContextSummary(max=10)
    │ Returns "USER: Write a binary search\n"
    │
    ▼
PromptManager.buildPrompt("system_base", "single", vars)
    │ Returns full system prompt with context + tools
    │
    ▼
LLMClient.chat(request)
    │ Returns ChatResponse with content containing <tool> tags
    │
    ▼
ToolExecutor.hasToolCalls(response) → true
    │
    ▼
ToolExecutor.executeToolCalls(response)
    │ Parses <tool name="write_file" arguments={"file_path":"...", "content":"..."} />
    │ SecurityGuard.check() → ok
    │ FileWriteTool.execute() → ToolResult.ok("Written 245 chars to src/Search.java")
    │
    ▼
messages.add(assistant(response))     // LLM's tool call
messages.add(user("Tool results:\n[write_file] Written 245 chars..."))
    │
    ▼
LLMClient.chat(request)              // Second LLM call
    │ Returns "I've created the binary search implementation..."
    │ No tool calls → break loop
    │
    ▼
MessageHandler.saveAssistantMessage()
    │ Final response saved to Context
    │
    ▼
Response returned to CLI → OutputFormatter → Terminal
```

## Token Budget Management

```
Message list token tracking:

Round 1: tokens = 500  (system + user)
Round 2: tokens = 3000 (system + user + assistant + tool_results)
Round 3: tokens = 5500 (all above + new LLM response + tool results)
...
Round N: tokens = 125,000  → TRIGGER PRUNING

Pruning: remove oldest non-system messages until ≤ 100,000 tokens
```

## Known Limitations

1. **MAX_TOOL_ROUNDS = 10** - Hard limit; no dynamic adjustment based on complexity
2. **No parallel tool execution** - Tools execute sequentially even when independent
3. **Token pruning is aggressive** - Drops oldest messages; may lose critical context
4. **No LLM retry** - Single attempt; no exponential backoff
5. **Streaming blocks on awaitAndGet** - Polling loop with Thread.sleep(50)
6. **Error handling returns error string** - Not exceptions; LLM errors become part of response
7. **Tool results appended as user messages** - May confuse LLM about message roles
8. **No tool-call validation** - Tool arguments parsed via regex; malformed JSON silently fails
9. **Fixed temperature (0.7)** - Not adjustable per task type
10. **maxTokens always 4096** - Not adaptive based on remaining context budget
