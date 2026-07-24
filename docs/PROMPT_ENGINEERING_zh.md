[English Version](PROMPT_ENGINEERING.md)

# 提示词工程（Prompt Engineering）

## 概述

AI Code Agent 中的提示词系统管理提示词模板（Prompt Templates）、变量替换和提示词策略。它提供了一个基于注册表的架构，模板和策略在启动时注册，在运行时组合以构建发送给 LLM 的最终系统提示词。

## 组件

```
┌──────────────────────────────────────────────────────┐
│                 PromptManager                         │
│  buildPrompt(templateId, strategyId, context)         │
│       │                                               │
│       ▼                                               │
│  ┌────────────────────┐    ┌─────────────────────┐   │
│  │  PromptRegistry     │    │   PromptStrategy     │   │
│  │  ├─ templates: Map  │    │   ├─ SINGLE          │   │
│  │  └─ strategies: Map │    │   ├─ CHAIN           │   │
│  │                      │    │   ├─ REACT           │   │
│  └────────────────────┘    │   ├─ REFLEXION        │   │
│                             │   ├─ TREE_OF_THOUGHT  │   │
│  ┌────────────────────┐    │   └─ MULTI_AGENT      │   │
│  │  PromptTemplate     │    └─────────────────────┘   │
│  │  ├─ id: String      │                              │
│  │  ├─ name: String    │                              │
│  │  ├─ template: String│    render(context)           │
│  │  ├─ type: PromptType│    ──► 替换 {{vars}}        │
│  │  └─ defaults: Map   │                              │
│  └────────────────────┘                              │
└──────────────────────────────────────────────────────┘
```

## 提示词模板

### 默认模板

在 `PromptManager.initDefaultTemplates()` 中注册：

| ID | 名称 | 类型 | 变量 |
|----|------|------|------|
| `system_base` | 基础系统提示词 | SYSTEM | `{{context}}`、`{{tools}}`、`{{tool_usage_hint}}` |
| `code_generation` | 代码生成 | USER | `{{input}}` |
| `code_review` | 代码审查 | USER | `{{code}}` |
| `code_debug` | 代码调试 | USER | `{{code}}`、`{{issue}}` |

### 模板渲染

模板使用 `{{variable}}` 语法进行替换：

```
模板:
"You are an AI coding assistant. Help users with programming tasks.

Context:
{{context}}

Available tools:
{{tools}}

{{tool_usage_hint}}"

变量:
  context        → 最近消息摘要
  tools          → ToolRegistry 中的工具描述
  tool_usage_hint → 如何格式化工具调用
```

渲染流程：
```
PromptManager.buildPrompt("system_base", "single", vars)
    │
    ▼
PromptRegistry.getTemplate("system_base")  → PromptTemplate
    │
    ▼
PromptRegistry.getStrategy("single")  → PromptStrategy
    │
    ▼
strategy.execute(template, context)
    │
    ▼
template.render(vars)  → 最终提示词字符串
```

## 提示词策略

### 策略类型

```
┌─────────────────────────────────────────────────────┐
│              PromptStrategy.StrategyType             │
├─────────────────────────────────────────────────────┤
│ SINGLE          │ 简单渲染，无增强                    │
│ CHAIN           │ 顺序链（与 SINGLE 相同）            │
│ REACT           │ 用推理模板增强                       │
│ REFLEXION       │ 用反思模板增强                       │
│ TREE_OF_THOUGHT │ 并行路径（与 SINGLE 相同）          │
│ MULTI_AGENT     │ 多智能体（与 SINGLE 相同）          │
└─────────────────────────────────────────────────────┘
```

### 策略执行

```java
// SINGLE / CHAIN / TREE_OF_THOUGHT / MULTI_AGENT
// → 直接 template.render(context)

// REACT
enriched.put("reasoning", "Thought: Analyze the request\nAction: Process\nObservation: Result");
template.render(enriched)

// REFLEXION
enriched.put("reflection", "Reflect on previous attempt and improve");
template.render(enriched)
```

## 提示词如何流向 LLM

```
User: "Write a Java sorting algorithm"
    │
    ▼
HarnessOrchestrator.processMessage(sessionId, userMessage)
    │
    ├─► MessageHandler.buildContextSummary(sessionId, maxMessages=10)
    │       → "USER: Write a Java sorting algorithm\n"
    │
    ├─► ToolExecutor.getRegistry().buildToolDescriptions()
    │       → "Available tools:\n- read_file: ...\n- write_file: ...\n"
    │
    ├─► promptVars = {
    │       "context": contextSummary,
    │       "tools": toolDescriptions,
    │       "user_request": userMessage,
    │       "tool_usage_hint": "To use a tool, respond with: <tool name=... />"
    │   }
    │
    ├─► PromptManager.buildPrompt("system_base", "single", promptVars)
    │       → template.render(vars)
    │       → "You are an AI coding assistant...\n\nContext:\n...\n\nTools:\n..."
    │
    ├─► 构建 ChatRequest
    │       messages: [system(prompt), user(userMessage)]
    │       model: "glm-4-flash"
    │       temperature: 0.7
    │       maxTokens: 4096
    │
    ▼
LLMClientFactory.getClientForModel("glm-4-flash")
    │
    ▼
LLMClient.chat(request)  → ChatResponse
```

## 提示词类型分类

```java
public enum PromptType {
    SYSTEM,          // 系统级指令
    USER,            // 面向用户的提示词
    ASSISTANT,       // 助手行为提示
    CHAIN_OF_THOUGHT, // 分步推理
    FEW_SHOT,        // 少样本示例
    ZERO_SHOT,       // 零样本分类
    COT,             // 思维链（Chain-of-Thought）
    REACT            // 推理 + 行动
}
```

## 变量替换机制

```java
// PromptTemplate.render()
String rendered = template;
for (Map.Entry<String, String> entry : allVars.entrySet()) {
    rendered = rendered.replace("{{" + entry.getKey() + "}}", entry.getValue());
}
return rendered;
```

- 默认值通过 `template.withDefault(key, value)` 设置
- 运行时值通过 `context` map 覆盖默认值
- 简单字符串替换（无转义，无嵌套模板）

## 降级行为

当 `PromptManager.buildPrompt()` 失败时：
```java
try {
    systemPrompt = promptManager.buildPrompt("system_base", currentStrategy, promptVars);
} catch (Exception e) {
    // 降级：使用硬编码的默认提示词
    systemPrompt = "You are an AI coding assistant. Help users with programming tasks.\n\n" +
        "Context:\n" + contextSummary + "\n\n" + toolDescriptions;
}
```

## 已知限制

1. **无模板继承** — 模板是扁平字符串，无组合或继承
2. **简单字符串替换** — 不转义模板内容中的 `{{`；不支持嵌套变量
3. **REACT/REFLEXION 策略是桩实现** — 仅添加静态增强文本，非动态推理链
4. **无少样本示例注入** — `FEW_SHOT` 类型存在但未在任何模板中使用
5. **无提示词版本管理** — 模板在启动时定义，无热重载
6. **策略选择是静态的** — 当前策略（`single`）只设置一次，不按任务动态选择
7. **工具描述每次调用都重新生成** — 可缓存，因为内容不变
8. **无提示词压缩** — 长上下文原样传递（Token 裁剪在消息层面，非提示词层面）
