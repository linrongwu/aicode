[English Version](HARNESS_ENGINEERING.md)

# Harness 工程（Harness Engineering）

## 概述

Harness 层是 AI Code Agent 的核心执行引擎。它编排提示词→LLM→工具→反馈循环，管理流式响应，并协调消息处理。`HarnessOrchestrator` 是驱动整个交互周期的核心类。

## 组件

```
┌─────────────────────────────────────────────────────────────┐
│                  HarnessOrchestrator                        │
│                                                             │
│  taskExecutor: TaskExecutor        （异步执行）             │
│  messageHandler: MessageHandler    （消息管理）             │
│  promptManager: PromptManager      （提示词构建）           │
│  contextManager: ContextManager    （上下文存储）           │
│  toolExecutor: ToolExecutor        （工具执行）             │
│  llmClientFactory: LLMClientFactory（LLM 路由）            │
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

## 核心循环：提示词 → LLM → 工具 → 反馈

```
┌─────────────────────────────────────────────────────────────┐
│                  processMessage() 核心循环                    │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 步骤 1: 构建上下文                                   │   │
│  │   MessageHandler.processUserMessage()                │   │
│  │   MessageHandler.buildContextSummary(max=10)         │   │
│  │   ToolExecutor.getRegistry().buildToolDescriptions() │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 步骤 2: 构建提示词                                   │   │
│  │   promptVars = {context, tools, user_request,        │   │
│  │                  tool_usage_hint}                     │   │
│  │   systemPrompt = PromptManager.buildPrompt(          │   │
│  │       "system_base", currentStrategy, promptVars)    │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 步骤 3: 构建消息                                     │   │
│  │   messages = [system(systemPrompt),                  │   │
│  │               user(userMessage)]                      │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 步骤 4: 工具调用循环（最多 10 轮）                    │   │
│  │                                                     │   │
│  │   for (round = 0; round < 10; round++) {           │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4a. Token 预算检查                       │    │   │
│  │     │   if tokens > 120,000:                   │    │   │
│  │     │     裁剪至 100,000                       │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4b. 调用 LLM                            │    │   │
│  │     │   ChatRequest {model, messages, temp=0.7│    │   │
│  │     │                 maxTokens=4096}          │    │   │
│  │     │   LLMClientFactory.getClientForModel()  │    │   │
│  │     │   LLMClient.chat(request)               │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4c. 检查工具调用                         │    │   │
│  │     │   if !hasToolCalls(response):           │    │   │
│  │     │     break（最终回答）                     │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4d. 执行工具                             │    │   │
│  │     │   toolResults = executeToolCalls(resp)  │    │   │
│  │     │   cleanResponse = stripToolCalls(resp)  │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │     ┌─────────────────────────────────────────┐    │   │
│  │     │ 4e. 将结果反馈给 LLM                     │    │   │
│  │     │   messages.add(assistant(response))     │    │   │
│  │     │   messages.add(user("Tool results:\n"   │    │   │
│  │     │               + toolResults))            │    │   │
│  │     └─────────────────────────────────────────┘    │   │
│  │   }                                                │   │
│  └─────────────────────────────────────────────────────┘   │
│                          │                                  │
│                          ▼                                  │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 步骤 5: 保存并返回                                   │   │
│  │   MessageHandler.saveAssistantMessage(sessionId,    │   │
│  │                                       response)     │   │
│  │   return response                                   │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

## 流式处理流程

```
processMessageStreaming(sessionId, userMessage, onToken)
    │
    │ 与 processMessage() 相同，但：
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
    └──► handler.awaitAndGet(120_000)  // 最多等待 2 分钟
```

## 任务执行

```java
// TaskExecutor 将 CompletableFuture 包装用于异步操作
public CompletableFuture<String> executeAsync(Supplier<String> task) {
    return CompletableFuture.supplyAsync(task, executorService);
}
// FixedThreadPool(4) - 最多 4 个并发任务
```

## 消息在系统中的流转

```
用户输入（"Write a binary search"）
    │
    ▼
MessageHandler.processUserMessage()
    │ 创建 Message(type=USER, content="Write a binary search")
    │ 添加到 Context.messages
    │
    ▼
MessageHandler.buildContextSummary(max=10)
    │ 返回 "USER: Write a binary search\n"
    │
    ▼
PromptManager.buildPrompt("system_base", "single", vars)
    │ 返回包含上下文 + 工具的完整系统提示词
    │
    ▼
LLMClient.chat(request)
    │ 返回包含 <tool> 标签的 ChatResponse
    │
    ▼
ToolExecutor.hasToolCalls(response) → true
    │
    ▼
ToolExecutor.executeToolCalls(response)
    │ 解析 <tool name="write_file" arguments={"file_path":"...", "content":"..."} />
    │ SecurityGuard.check() → ok
    │ FileWriteTool.execute() → ToolResult.ok("Written 245 chars to src/Search.java")
    │
    ▼
messages.add(assistant(response))     // LLM 的工具调用
messages.add(user("Tool results:\n[write_file] Written 245 chars..."))
    │
    ▼
LLMClient.chat(request)              // 第二次 LLM 调用
    │ 返回 "I've created the binary search implementation..."
    │ 无工具调用 → 退出循环
    │
    ▼
MessageHandler.saveAssistantMessage()
    │ 最终响应保存到 Context
    │
    ▼
响应返回给 CLI → OutputFormatter → 终端
```

## Token 预算管理

```
消息列表 token 跟踪：

第 1 轮: tokens = 500  （系统 + 用户）
第 2 轮: tokens = 3000 （系统 + 用户 + 助手 + 工具结果）
第 3 轮: tokens = 5500 （以上全部 + 新 LLM 响应 + 工具结果）
...
第 N 轮: tokens = 125,000  → 触发裁剪

裁剪：移除最早的非系统消息，直到 ≤ 100,000 tokens
```

## 已知限制

1. **MAX_TOOL_ROUNDS = 10** — 硬限制；不根据复杂度动态调整
2. **无并行工具执行** — 即使工具之间独立，也顺序执行
3. **Token 裁剪过于激进** — 丢弃最早的消息；可能丢失关键上下文
4. **无 LLM 重试** — 单次尝试；无指数退避
5. **流式输出在 awaitAndGet 上阻塞** — 使用 Thread.sleep(50) 的轮询循环
6. **错误处理返回错误字符串** — 而非异常；LLM 错误成为响应的一部分
7. **工具结果作为用户消息追加** — 可能混淆 LLM 对消息角色的理解
8. **无工具调用验证** — 工具参数通过正则表达式解析；格式错误的 JSON 静默失败
9. **固定温度（0.7）** — 不按任务类型调整
10. **maxTokens 始终为 4096** — 不根据剩余上下文预算自适应调整
