[中文版本](INDEX_zh.md)

# AI Code Agent Documentation Index

## Overview

AI Code Agent is an intelligent CLI-based coding assistant built in Java with Spring Framework. It features a 4-layer architecture (CLI → Management → Core → Common), supports multiple LLM providers, provides tool-use capabilities for file/shell/git operations, and includes a 3-layer memory system with vector-based semantic search.

## Documentation Files

| Document | Description | Key Source Files |
|----------|-------------|------------------|
| [ARCHITECTURE.md](ARCHITECTURE.md) | Overall architecture, module dependencies, deployment | `AppConfig.java`, `Application.java` |
| [PROMPT_ENGINEERING.md](PROMPT_ENGINEERING.md) | Prompt templates, strategies, variable substitution | `PromptManager.java`, `PromptTemplate.java`, `PromptStrategy.java`, `PromptRegistry.java` |
| [CONTEXT_ENGINEERING.md](CONTEXT_ENGINEERING.md) | Context manager, message history, token counting | `ContextManager.java`, `Context.java`, `Message.java`, `TokenCounter.java` |
| [HARNESS_ENGINEERING.md](HARNESS_ENGINEERING.md) | HarnessOrchestrator core loop, tool-call cycle | `HarnessOrchestrator.java`, `MessageHandler.java`, `TaskExecutor.java`, `TokenStreamHandler.java` |
| [LOOP_ENGINEERING.md](LOOP_ENGINEERING.md) | Loop system (5 loop types), iteration tracking | `Loop.java`, `LoopManager.java`, `LoopStrategy.java`, `IterationTracker.java` |
| [REFLECTION.md](REFLECTION.md) | LLM-based reflection with strategy pattern | `ReflectionStrategyManager.java`, `LlmReflectionStrategy.java`, `Agent.java` |
| [PLANNING.md](PLANNING.md) | Loop-based planning, task execution | `Agent.java`, `LoopManager.java`, `LoopStrategy.java` |
| [MEMORY.md](MEMORY.md) | 3-layer memory system | `MemoryManager.java`, `InMemoryVectorStorage.java`, `SimpleEmbeddingService.java`, `FileStorage.java` |
| [TOOL_USE.md](TOOL_USE.md) | 6 tools, ToolExecutor, SecurityGuard | `Tool.java`, `ToolExecutor.java`, `ToolCallParser.java`, `SecurityGuard.java` |
| [LLM_ADAPTERS.md](LLM_ADAPTERS.md) | LLMClient interface, 3 adapters, model routing | `LLMClient.java`, `OpenAIAdapter.java`, `ClaudeAdapter.java`, `OllamaAdapter.java`, `ModelRegistry.java`, `ApiKeyStore.java` |
| [CLI_COMMANDS.md](CLI_COMMANDS.md) | All CLI commands | `AiCodeCliApplication.java`, `CommandProcessor.java`, `UserInputParser.java`, `OutputFormatter.java` |
| [TOKEN_ESTIMATION.md](TOKEN_ESTIMATION.md) | Token estimation algorithm analysis | `TokenCounter.java` |
| [TECHNICAL_ANALYSIS.md](TECHNICAL_ANALYSIS.md) | Current implementation vs mainstream agent technologies | All modules |
| [AUTO_MODEL_SELECTION.md](AUTO_MODEL_SELECTION.md) | Auto model selection for cost optimization (planned) | Future feature |
| [TEST_CASES.md](TEST_CASES.md) | Full test case reference (109 tests) | All test classes |
| [MANUAL_TEST_GUIDE.md](MANUAL_TEST_GUIDE.md) | Manual gray-box test guide (51 scenarios, 100% user-facing coverage) | All features |

## Architecture Summary

```
┌──────────────────────────────────────────────────────┐
│                  CLI Layer                           │
│  AiCodeCliApplication → CommandProcessor            │
│  UserInputParser → ParsedCommand → OutputFormatter   │
├──────────────────────────────────────────────────────┤
│               Management Layer                       │
│  SessionManager  ModelManager  MemoryManager         │
│  SkillManager    ConfigService                       │
├──────────────────────────────────────────────────────┤
│                   Core Layer                         │
│  Agent → HarnessOrchestrator → LLMClientFactory      │
│  PromptManager → ContextManager → ToolExecutor       │
│  LoopManager → ReflectionStrategyManager              │
├──────────────────────────────────────────────────────┤
│                  Common Layer                        │
│  Result<T>  CommonUtils                              │
└──────────────────────────────────────────────────────┘
```

## Quick Navigation

- **New to the project?** Start with [ARCHITECTURE.md](ARCHITECTURE.md)
- **Understanding prompts?** Read [PROMPT_ENGINEERING.md](PROMPT_ENGINEERING.md)
- **Tool system?** See [TOOL_USE.md](TOOL_USE.md)
- **Memory system?** Check [MEMORY.md](MEMORY.md)
- **CLI usage?** See [CLI_COMMANDS.md](CLI_COMMANDS.md)
