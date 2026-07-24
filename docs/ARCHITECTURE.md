[中文版本](ARCHITECTURE_zh.md)

# Architecture Overview

## Overview

AI Code Agent is a Java-based intelligent coding assistant with a 4-layer architecture. The system uses Spring Framework for dependency injection, supports multiple LLM providers, and provides tool-use capabilities for interacting with the file system, shell, and git.

## Module Structure

```
aicode/
├── aicode-common/        # Shared utilities (Result<T>, CommonUtils)
├── aicode-core/          # Core AI engine
│   ├── agent/            # Agent controller, ReflectionStrategyManager
│   ├── context/          # ContextManager, Context, Message, TokenCounter
│   ├── harness/          # HarnessOrchestrator, MessageHandler, TaskExecutor
│   ├── llm/              # LLMClient interface + 3 adapters
│   ├── prompt/           # PromptManager, PromptTemplate, PromptStrategy
│   └── tool/             # 6 tools + ToolExecutor + SecurityGuard
├── aicode-management/    # Management layer
│   ├── config/           # ConfigService
│   ├── memory/           # MemoryManager, VectorStorage, FileStorage
│   ├── model/            # ModelManager, ModelInfo, ModelConfig
│   ├── session/          # SessionManager
│   └── skill/            # SkillManager
└── aicode-cli/           # CLI application
    └── interaction/      # CommandProcessor, UserInputParser, OutputFormatter
```

## 4-Layer Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        CLI Layer                            │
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
│                     Management Layer                        │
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
│                       Core Layer                            │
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
│  │              LLM Adapters                           │   │
│  │  LLMClient ◄── OpenAIAdapter (OpenAI/DeepSeek/...)  │   │
│  │           ◄── ClaudeAdapter (Anthropic)             │   │
│  │           ◄── OllamaAdapter   (Local)               │   │
│  │  ModelRegistry ◄── ApiKeyStore                      │   │
│  └─────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│                     Common Layer                            │
│  Result<T>  CommonUtils                                     │
└─────────────────────────────────────────────────────────────┘
```

## Data Flow

```
User Input
    │
    ▼
UserInputParser.parseInput()
    │
    ├──► CommandType (MESSAGE / HELP / MODELS / ...)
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
    │        ├──► ToolExecutor.executeToolCalls()  (if tool calls detected)
    │        │        │
    │        │        ├──► ToolCallParser.parse()
    │        │        ├──► SecurityGuard.check()
    │        │        └──► Tool.execute()
    │        │
    │        └──► response (loop up to MAX_TOOL_ROUNDS=10)
    │
    ▼
OutputFormatter.formatAIResponse()
    │
    ▼
Terminal Output (with ANSI colors for streaming)
```

## Spring Configuration

`AppConfig.java` wires all beans together:

```java
@Configuration
public class AppConfig {
    // Core
    @Bean PromptRegistry, PromptManager, ContextManager
    @Bean TaskExecutor, MessageHandler
    @Bean LLMClientFactory, ModelRegistry, ApiKeyStore

    // Tools
    @Bean ToolRegistry (registers 6 tools)
    @Bean SecurityGuard, ToolExecutor
    @Bean HarnessOrchestrator, LoopManager

    // Management
    @Bean EmbeddingService, VectorStorage, FileStorage
    @Bean MemoryManager, SessionManager, ModelManager, SkillManager

    // CLI
    @Bean UserInputParser, OutputFormatter, CommandProcessor
}
```

## Key Design Patterns

| Pattern | Location | Purpose |
|---------|----------|---------|
| Strategy | `PromptStrategy`, `LoopStrategy` | Interchangeable prompt/loop strategies |
| Factory | `LLMClientFactory` | Model → adapter routing |
| Registry | `ToolRegistry`, `PromptRegistry`, `ModelRegistry` | Extensible registrations |
| Observer | `TokenStreamHandler` (Flow.Subscriber) | Streaming LLM output |
| Builder | `ChatRequest.Builder`, `Session.builder()` | Complex object construction |
| Template Method | `HarnessOrchestrator.processMessage()` | Core prompt→LLM→tool loop |

## Deployment

The application runs as a standalone Java CLI application:

```
# Build
mvn clean package

# Run
java -jar aicode-cli/target/aicode-cli.jar

# Or via Spring Boot
mvn spring-boot:run -pl aicode-cli
```

## Known Limitations

1. **Token estimation** - `TokenCounter` uses simplified character-level estimation (~85-90% accuracy), not production-grade tokenization (see TOKEN_ESTIMATION.md for details)
2. **No streaming context pruning** - Token pruning only happens during message processing, not in real-time
3. **Single-session design** - `HarnessOrchestrator` handles one session at a time in the main loop
4. **Thread pool fixed at 4** - `TaskExecutor` uses `newFixedThreadPool(4)`
5. **No retry/backoff** - LLM calls fail immediately on error without retry logic
6. **Ollama timeout** - 300s timeout for local models may be excessive or insufficient depending on hardware
7. **Vector search uses bucket indexing** - `InMemoryVectorStorage` uses 64-bucket indexing for similarity search; production should use HNSW/IVF indexes
8. **Context persistence is periodic** - `ContextPersistence` syncs every 1 second; up to 1 second of data may be lost on crash
