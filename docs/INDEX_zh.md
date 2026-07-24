[English Version](INDEX.md)

# AI Code Agent 文档索引

## 概述

AI Code Agent 是一个基于 Java 的智能编码助手，采用 Spring 框架构建。它具有四层架构（CLI → 管理层 → 核心层 → 通用层），支持多种 LLM 提供商，提供工具使用能力（文件/shell/git 操作），并包含一个三层记忆系统，支持基于向量的语义搜索。

## 文档文件

| 文档 | 描述 | 关键源文件 |
|------|------|-----------|
| [ARCHITECTURE_zh.md](ARCHITECTURE_zh.md) | 整体架构、模块依赖、部署 | `AppConfig.java`、`Application.java` |
| [PROMPT_ENGINEERING_zh.md](PROMPT_ENGINEERING_zh.md) | 提示词模板（Prompt Templates）、策略、变量替换 | `PromptManager.java`、`PromptTemplate.java`、`PromptStrategy.java`、`PromptRegistry.java` |
| [CONTEXT_ENGINEERING_zh.md](CONTEXT_ENGINEERING_zh.md) | 上下文管理器（Context Manager）、消息历史、Token 计数 | `ContextManager.java`、`Context.java`、`Message.java`、`TokenCounter.java` |
| [HARNESS_ENGINEERING_zh.md](HARNESS_ENGINEERING_zh.md) | HarnessOrchestrator 核心循环、工具调用周期 | `HarnessOrchestrator.java`、`MessageHandler.java`、`TaskExecutor.java`、`TokenStreamHandler.java` |
| [LOOP_ENGINEERING_zh.md](LOOP_ENGINEERING_zh.md) | 循环系统（5 种循环类型）、迭代跟踪 | `Loop.java`、`LoopManager.java`、`LoopStrategy.java`、`IterationTracker.java` |
| [REFLECTION_zh.md](REFLECTION_zh.md) | LLM 反思评估 + 策略模式 | `ReflectionStrategyManager.java`、`LlmReflectionStrategy.java`、`Agent.java` |
| [PLANNING_zh.md](PLANNING_zh.md) | 基于循环的规划（Loop-based Planning）、任务执行 | `Agent.java`、`LoopManager.java`、`LoopStrategy.java` |
| [MEMORY_zh.md](MEMORY_zh.md) | 三层记忆系统 | `MemoryManager.java`、`InMemoryVectorStorage.java`、`SimpleEmbeddingService.java`、`FileStorage.java` |
| [TOOL_USE_zh.md](TOOL_USE_zh.md) | 6 个工具、ToolExecutor、SecurityGuard | `Tool.java`、`ToolExecutor.java`、`ToolCallParser.java`、`SecurityGuard.java` |
| [LLM_ADAPTERS.md](LLM_ADAPTERS.md) | LLMClient 接口、3 个适配器、模型路由 | `LLMClient.java`、`OpenAIAdapter.java`、`ClaudeAdapter.java`、`OllamaAdapter.java`、`ModelRegistry.java`、`ApiKeyStore.java` |
| [CLI_COMMANDS_zh.md](CLI_COMMANDS_zh.md) | 所有 CLI 命令 | `AiCodeCliApplication.java`、`CommandProcessor.java`、`UserInputParser.java`、`OutputFormatter.java` |
| [TOKEN_ESTIMATION_zh.md](TOKEN_ESTIMATION_zh.md) | Token 估算算法分析 | `TokenCounter.java` |
| [TECHNICAL_ANALYSIS_zh.md](TECHNICAL_ANALYSIS_zh.md) | 当前实现 vs 主流 Agent 开发技术对比分析 | 全部模块 |
| [AUTO_MODEL_SELECTION_zh.md](AUTO_MODEL_SELECTION_zh.md) | 自动模型选择与成本优化（未来功能） | 规划中 |
| [TEST_CASES_zh.md](TEST_CASES_zh.md) | 全功能测试用例参考（109 个测试） | 全部测试类 |
| [MANUAL_TEST_GUIDE_zh.md](MANUAL_TEST_GUIDE_zh.md) | 手动灰度测试指南（51 个场景，用户可见功能 100% 覆盖） | 全部功能 |

## 架构概览

```
┌──────────────────────────────────────────────────────┐
│                    CLI 层                             │
│  AiCodeCliApplication → CommandProcessor            │
│  UserInputParser → ParsedCommand → OutputFormatter   │
├──────────────────────────────────────────────────────┤
│                   管理层                              │
│  SessionManager  ModelManager  MemoryManager         │
│  SkillManager    ConfigService                       │
├──────────────────────────────────────────────────────┤
│                   核心层                              │
│  Agent → HarnessOrchestrator → LLMClientFactory      │
│  PromptManager → ContextManager → ToolExecutor       │
│  LoopManager → ReflectionStrategyManager              │
├──────────────────────────────────────────────────────┤
│                  通用层                               │
│  Result<T>  CommonUtils                              │
└──────────────────────────────────────────────────────┘
```

## 快速导航

- **项目新手？** 从 [ARCHITECTURE_zh.md](ARCHITECTURE_zh.md) 开始
- **了解提示词（Prompt）？** 阅读 [PROMPT_ENGINEERING_zh.md](PROMPT_ENGINEERING_zh.md)
- **工具系统？** 查看 [TOOL_USE_zh.md](TOOL_USE_zh.md)
- **记忆系统？** 查看 [MEMORY_zh.md](MEMORY_zh.md)
- **CLI 用法？** 查看 [CLI_COMMANDS_zh.md](CLI_COMMANDS_zh.md)
