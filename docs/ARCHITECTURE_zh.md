[English Version](ARCHITECTURE.md)

# 架构概览

## 概述

AI Code Agent 是一个基于 Java 的智能编码助手，采用四层架构。系统使用 Spring 框架进行依赖注入（Dependency Injection），支持多种 LLM 提供商，并提供与文件系统、shell 和 git 交互的工具使用能力。

## 模块结构

```
aicode/
├── aicode-common/        # 共享工具类（Result<T>、CommonUtils）
├── aicode-core/          # 核心 AI 引擎
│   ├── agent/            # Agent 控制器、ReflectionStrategyManager
│   ├── context/          # ContextManager、Context、Message、TokenCounter
│   ├── harness/          # HarnessOrchestrator、MessageHandler、TaskExecutor
│   ├── llm/              # LLMClient 接口 + 3 个适配器
│   ├── prompt/           # PromptManager、PromptTemplate、PromptStrategy
│   └── tool/             # 6 个工具 + ToolExecutor + SecurityGuard
├── aicode-management/    # 管理层
│   ├── config/           # ConfigService
│   ├── memory/           # MemoryManager、VectorStorage、FileStorage
│   ├── model/            # ModelManager、ModelInfo、ModelConfig
│   ├── session/          # SessionManager
│   └── skill/            # SkillManager
└── aicode-cli/           # CLI 应用
    └── interaction/      # CommandProcessor、UserInputParser、OutputFormatter
```

## 四层架构

```
┌─────────────────────────────────────────────────────────────┐
│                        CLI 层                                │
│                                                             │
│  AiCodeCliApplication                                       │
│       │                                                     │
│       ▼                                                     │
│  UserInputParser ──► ParsedCommand ──► CommandType          │
│       │                                                     │
│       ▼                                                     │
│  CommandProcessor ──► OutputFormatter                       │
│       │                                                     │
│       ▼                                                     │
│  SessionManager / ModelManager / SkillManager               │
├─────────────────────────────────────────────────────────────┤
│                       管理层                                 │
│                                                             │
│  ┌──────────────┐ ┌──────────────┐ ┌──────────────────┐    │
│  │ SessionManager│ │ ModelManager │ │  MemoryManager   │    │
│  │  └─Impl       │ │  └─Impl      │ │  └─Impl          │    │
│  └──────────────┘ └──────────────┘ │  ├─VectorStorage  │    │
│                                     │  ├─FileStorage    │    │
│  ┌──────────────┐ ┌──────────────┐ │  └─EmbeddingSvc   │    │
│  │ SkillManager  │ │ ConfigService│ └──────────────────┘    │
│  │  └─Impl       │ │  └─Impl      │                        │
│  └──────────────┘ └──────────────┘                        │
├─────────────────────────────────────────────────────────────┤
│                       核心层                                 │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │                   Agent                             │   │
│  │  process() ──► processWithReflection()              │   │
│  └────────┬──────────────────┬─────────────────────────┘   │
│           │                  │                              │
│           ▼                  ▼                              │
│  ┌────────────────┐  ┌──────────────────────┐             │
│  │HarnessOrchestrator│  │  LoopManager        │             │
│  │  ├─MessageHandler │  │  ├─LoopStrategy     │             │
│  │  ├─PromptManager  │  │  └─IterationTracker │             │
│  │  ├─ToolExecutor   │  └──────────────────────┘           │
│  │  └─LLMClientFactory│                                    │
│  └────────┬───────────────┬────────────────────────┘       │
│           │               │                                │
│           ▼               ▼                                │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │
│  │ PromptManager │  │ContextManager│  │ ToolExecutor  │    │
│  │ └─Registry    │  │ └─Context    │  │ ├─ToolRegistry│    │
│  │ └─Strategy    │  │ └─Message    │  │ ├─ToolCallPars│    │
│  │ └─Template    │  │ └─TokenCount │  │ └─SecurityGrd │    │
│  └──────────────┘  └──────────────┘  └──────────────┘    │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │              LLM 适配器                              │   │
│  │  LLMClient ◄── OpenAIAdapter（OpenAI/DeepSeek/...） │   │
│  │           ◄── ClaudeAdapter（Anthropic）            │   │
│  │           ◄── OllamaAdapter  （本地）               │   │
│  │  ModelRegistry ◄── ApiKeyStore                      │   │
│  └─────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│                       通用层                                 │
│  Result<T>  CommonUtils                                     │
└─────────────────────────────────────────────────────────────┘
```

## 数据流

```
用户输入
    │
    ▼
UserInputParser.parseInput()
    │
    ├──► CommandType（MESSAGE / HELP / MODELS / ...）
    │
    ▼
CommandProcessor.processCommand()
    │
    ├──► handleMessage()
    │        │
    │        ▼
    │    HarnessOrchestrator.processMessage()
    │        │
    │        ├──► MessageHandler.buildContextSummary()
    │        ├──► PromptManager.buildPrompt()
    │        ├──► LLMClient.chat() / chatStream()
    │        ├──► ToolExecutor.executeToolCalls()（如果检测到工具调用）
    │        │        │
    │        │        ├──► ToolCallParser.parse()
    │        │        ├──► SecurityGuard.check()
    │        │        └──► Tool.execute()
    │        │
    │        └──► response（循环最多 MAX_TOOL_ROUNDS=10 轮）
    │
    ▼
OutputFormatter.formatAIResponse()
    │
    ▼
终端输出（流式输出带 ANSI 颜色）
```

## Spring 配置

`AppConfig.java` 将所有 Bean 组装在一起：

```java
@Configuration
public class AppConfig {
    // 核心
    @Bean PromptRegistry, PromptManager, ContextManager
    @Bean TaskExecutor, MessageHandler
    @Bean LLMClientFactory, ModelRegistry, ApiKeyStore

    // 工具
    @Bean ToolRegistry（注册 6 个工具）
    @Bean SecurityGuard, ToolExecutor
    @Bean HarnessOrchestrator, LoopManager

    // 管理
    @Bean EmbeddingService, VectorStorage, FileStorage
    @Bean MemoryManager, SessionManager, ModelManager, SkillManager

    // CLI
    @Bean UserInputParser, OutputFormatter, CommandProcessor
}
```

## 关键设计模式

| 模式 | 位置 | 用途 |
|------|------|------|
| 策略模式（Strategy） | `PromptStrategy`、`LoopStrategy` | 可互换的提示词/循环策略 |
| 工厂模式（Factory） | `LLMClientFactory` | 模型 → 适配器路由 |
| 注册表模式（Registry） | `ToolRegistry`、`PromptRegistry`、`ModelRegistry` | 可扩展的注册机制 |
| 观察者模式（Observer） | `TokenStreamHandler`（Flow.Subscriber） | 流式 LLM 输出 |
| 构建器模式（Builder） | `ChatRequest.Builder`、`Session.builder()` | 复杂对象构建 |
| 模板方法模式（Template Method） | `HarnessOrchestrator.processMessage()` | 核心 prompt→LLM→tool 循环 |

## 部署

应用程序作为独立 Java CLI 应用运行：

```
# 构建
mvn clean package

# 运行
java -jar aicode-cli/target/aicode-cli-cli.jar

# 或通过 Spring Boot
mvn spring-boot:run -pl aicode-cli
```

## 已知限制

1. **仅内存上下文** — `ContextManager` 使用 `ConcurrentHashMap` 存储上下文；重启后丢失
2. **Token 估算** — `TokenCounter` 使用简化的 BPE（约 85-90% 准确率），非生产级分词器
3. **无流式上下文裁剪** — Token 裁剪仅在消息处理时发生，非实时
4. **单会话设计** — `HarnessOrchestrator` 在主循环中一次处理一个会话
5. **线程池固定为 4** — `TaskExecutor` 使用 `newFixedThreadPool(4)`
6. **工具调用格式为自定义格式** — 使用 `<tool name="..." arguments={...} />` 而非标准 function-calling API
7. **SecurityGuard 基于白名单** — 被阻止的命令是硬编码的，不可配置
8. **无重试/退避机制** — LLM 调用出错时立即失败，无重试逻辑
9. **Ollama 超时** — 本地模型 300 秒超时，根据硬件可能过长或不足
10. **向量搜索为暴力搜索** — `InMemoryVectorStorage` 扫描所有记录；无索引优化
