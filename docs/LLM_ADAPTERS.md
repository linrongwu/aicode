[中文版本](LLM_ADAPTERS.md)

# LLM Adapter Layer

## Overview

The LLM adapter layer handles communication with different AI model provider APIs. It uses the adapter pattern to provide a unified interface while isolating differences between providers.

## Architecture

```
┌─────────────────────────────────────────────────────┐
│              LLMClientFactory                        │
│  Two-level routing: model ID → provider → LLMClient  │
│  Lazy loading: creates adapters on first use based   │
│  on ModelRegistry + ApiKeyStore                      │
└───────────┬─────────────────────────────────────────┘
            │ getClientForModel("glm-4-flash")
            ↓
┌─────────────────────────────────────────────────────┐
│              LLMClient (interface)                   │
│  chat(ChatRequest) → ChatResponse                   │
│  chatStream(request, subscriber) → void              │
└───────────┬──────────┬──────────┬───────────────────┘
            ↓          ↓          ↓
   ┌────────────┐ ┌──────────┐ ┌────────────┐
   │ OpenAI     │ │ Claude   │ │ Ollama     │
   │ Adapter    │ │ Adapter  │ │ Adapter    │
   └────────────┘ └──────────┘ └────────────┘
   POST /v1/      POST /v1/    POST /api/
   chat/          messages     chat
   completions
```

## Core Classes

| Class | Responsibility |
|-------|---------------|
| `LLMClient` | Unified interface: chat + chatStream |
| `ChatMessage` | Message record: role + content |
| `ChatRequest` | Request record: model + messages + temperature + maxTokens + stream |
| `ChatResponse` | Response record: content + model + token usage + finishReason |
| `LLMClientFactory` | Routing factory: modelId → provider → adapter |
| `ModelRegistry` | 16 preset model definitions |
| `ApiKeyStore` | Local API Key persistence (~/.aicode/keys.json) |

## Adapter Implementations

### OpenAI Adapter (compatible with DeepSeek / Moonshot / Zhipu)

```
Request format:
POST /v1/chat/completions
{
  "model": "glm-4-flash",
  "messages": [{"role":"system","content":"..."}, {"role":"user","content":"..."}],
  "temperature": 0.7,
  "max_tokens": 4096,
  "stream": false
}

Response format:
{
  "choices": [{"message": {"content": "..."}, "finish_reason": "stop"}],
  "usage": {"prompt_tokens": 100, "completion_tokens": 200}
}
```

### Claude Adapter

```
Request format:
POST /v1/messages
Headers: x-api-key, anthropic-version: 2023-06-01
{
  "model": "claude-3-5-sonnet",
  "system": "System prompt",      ← Claude-specific parameter
  "messages": [{"role":"user","content":"..."}],
  "max_tokens": 4096
}

Response format:
{
  "content": [{"type":"text","text":"..."}],
  "usage": {"input_tokens": 100, "output_tokens": 200}
}
```

### Ollama Adapter

```
Request format:
POST /api/chat
{
  "model": "llama3",
  "messages": [{"role":"user","content":"..."}],
  "stream": false
}
```

## API Key Management

```
Priority:
1. Environment variables (ZHIPU_API_KEY / OPENAI_API_KEY / ...)
2. Local file (~/.aicode/keys.json)
3. Interactive input (/key set <provider> <key>)
```

## Model Routing

```
/model glm-4-flash
  → LLMClientFactory.getClientForModel("glm-4-flash")
    → ModelRegistry lookup: glm-4-flash → provider=zhipu
    → ApiKeyStore lookup: zhipu has key
    → Create OpenAIAdapter(key, "https://open.bigmodel.cn/api/paas/v4")
    → Subsequent calls routed through this adapter
```

## Known Limitations

- No retry/backoff mechanism
- No rate limit handling
- ApiKeyStore stores keys in plaintext (no encryption)
- Streaming output relies on each provider's SSE protocol implementation
