[中文版本](PROMPT_ENGINEERING_zh.md)

# Prompt Engineering

## Overview

The prompt system in AI Code Agent manages prompt templates, variable substitution, and prompt strategies. It provides a registry-based architecture where templates and strategies are registered at startup and composed at runtime to build the final system prompt sent to the LLM.

## Components

```
┌──────────────────────────────────────────────────────┐
│                 PromptManager                        │
│  buildPrompt(templateId, strategyId, context)        │
│       │                                              │
│       ▼                                              │
│  ┌────────────────────┐    ┌─────────────────────┐  │
│  │  PromptRegistry     │    │   PromptStrategy     │  │
│  │  ├─ templates: Map  │    │   ├─ SINGLE          │  │
│  │  └─ strategies: Map │    │   ├─ CHAIN           │  │
│  │                      │    │   ├─ REACT           │  │
│  └────────────────────┘    │   ├─ REFLEXION        │  │
│                             │   ├─ TREE_OF_THOUGHT  │  │
│  ┌────────────────────┐    │   └─ MULTI_AGENT      │  │
│  │  PromptTemplate     │    └─────────────────────┘  │
│  │  ├─ id: String      │                             │
│  │  ├─ name: String    │                             │
│  │  ├─ template: String│    render(context)          │
│  │  ├─ type: PromptType│    ──► replaces {{vars}}   │
│  │  └─ defaults: Map   │                             │
│  └────────────────────┘                             │
└──────────────────────────────────────────────────────┘
```

## Prompt Templates

### Default Templates

Registered in `PromptManager.initDefaultTemplates()`:

| ID | Name | Type | Variables |
|----|------|------|-----------|
| `system_base` | Base System Prompt | SYSTEM | `{{context}}`, `{{tools}}`, `{{tool_usage_hint}}` |
| `code_generation` | Code Generation | USER | `{{input}}` |
| `code_review` | Code Review | USER | `{{code}}` |
| `code_debug` | Code Debug | USER | `{{code}}`, `{{issue}}` |

### Template Rendering

Templates use `{{variable}}` syntax for substitution:

```
Template:
"You are an AI coding assistant. Help users with programming tasks.

Context:
{{context}}

Available tools:
{{tools}}

{{tool_usage_hint}}"

Variables:
  context        → recent messages summary
  tools          → tool descriptions from ToolRegistry
  tool_usage_hint → how to format tool calls
```

Rendering flow:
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
template.render(vars)  → final prompt string
```

## Prompt Strategies

### Strategy Types

```
┌─────────────────────────────────────────────────────┐
│              PromptStrategy.StrategyType            │
├─────────────────────────────────────────────────────┤
│ SINGLE          │ Simple render, no enrichment      │
│ CHAIN           │ Sequential chain (same as SINGLE) │
│ REACT           │ Enriches with reasoning template   │
│ REFLEXION       │ Enriches with reflection template  │
│ TREE_OF_THOUGHT │ Parallel paths (same as SINGLE)   │
│ MULTI_AGENT     │ Multi-agent (same as SINGLE)      │
└─────────────────────────────────────────────────────┘
```

### Strategy Execution

```java
// SINGLE / CHAIN / TREE_OF_THOUGHT / MULTI_AGENT
// → Direct template.render(context)

// REACT
enriched.put("reasoning", "Thought: Analyze the request\nAction: Process\nObservation: Result");
template.render(enriched)

// REFLEXION
enriched.put("reflection", "Reflect on previous attempt and improve");
template.render(enriched)
```

## How Prompts Flow to LLM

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
    ├─► Build ChatRequest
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

## Prompt Type Classification

```java
public enum PromptType {
    SYSTEM,          // System-level instructions
    USER,            // User-facing prompts
    ASSISTANT,       // Assistant behavior hints
    CHAIN_OF_THOUGHT, // Step-by-step reasoning
    FEW_SHOT,        // Few-shot examples
    ZERO_SHOT,       // Zero-shot classification
    COT,             // Chain-of-thought
    REACT            // Reasoning + Action
}
```

## Variable Substitution Mechanism

```java
// PromptTemplate.render()
String rendered = template;
for (Map.Entry<String, String> entry : allVars.entrySet()) {
    rendered = rendered.replace("{{" + entry.getKey() + "}}", entry.getValue());
}
return rendered;
```

- Default values set via `template.withDefault(key, value)`
- Runtime values override defaults via `context` map
- Simple string replacement (no escaping, no nested templates)

## Fallback Behavior

When `PromptManager.buildPrompt()` fails:
```java
try {
    systemPrompt = promptManager.buildPrompt("system_base", currentStrategy, promptVars);
} catch (Exception e) {
    // Degraded: use hardcoded default prompt
    systemPrompt = "You are an AI coding assistant. Help users with programming tasks.\n\n" +
        "Context:\n" + contextSummary + "\n\n" + toolDescriptions;
}
```

## Known Limitations

1. **No template inheritance** - Templates are flat strings, no composition or inheritance
2. **Simple string replacement** - No escaping of `{{` in template content; nested variables not supported
3. **REACT/REFLEXION strategies are stubs** - Only add static enrichment text, not dynamic reasoning chains
4. **No few-shot example injection** - `FEW_SHOT` type exists but is not used in any template
5. **No prompt versioning** - Templates are defined at startup, no hot-reload
6. **Strategy selection is static** - Current strategy (`single`) is set once, not dynamically chosen per task
7. **Tool descriptions are regenerated every call** - Could be cached since they don't change
8. **No prompt compression** - Long contexts are passed as-is (token pruning happens at message level, not prompt level)
