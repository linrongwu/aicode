[English Version](LLM_ADAPTERS.md)

# LLM 适配器层

## 概述

LLM 适配器层负责与不同 AI 模型提供商的 API 交互。采用适配器模式（Adapter Pattern），统一接口，隔离差异。

## 架构

```
┌─────────────────────────────────────────────────────┐
│              LLMClientFactory                        │
│  两层路由: 模型 ID → 提供商 → LLMClient              │
│  懒加载: 首次使用时根据 ModelRegistry + ApiKeyStore   │
│          自动创建适配器                               │
└───────────┬─────────────────────────────────────────┘
            │ getClientForModel("glm-4-flash")
            ↓
┌─────────────────────────────────────────────────────┐
│              LLMClient（接口）                       │
│  chat(ChatRequest) → ChatResponse                   │
│  chatStream(request, subscriber) → void              │
└───────────┬──────────┬──────────┬───────────────────┘
            ↓          ↓          ↓
   ┌────────────┐ ┌──────────┐ ┌────────────┐
   │ OpenAI     │ │ Claude   │ │ Ollama     │
   │ 适配器     │ │ 适配器   │ │ 适配器     │
   └────────────┘ └──────────┘ └────────────┘
   POST /v1/      POST /v1/    POST /api/
   chat/          messages     chat
   completions
```

## 核心类

| 类 | 职责 |
|----|------|
| `LLMClient` | 统一接口：chat + chatStream |
| `ChatMessage` | 消息 record：role + content |
| `ChatRequest` | 请求 record：model + messages + temperature + maxTokens + stream |
| `ChatResponse` | 响应 record：content + model + token 用量 + finishReason |
| `LLMClientFactory` | 路由工厂：modelId → 提供商 → 适配器 |
| `ModelRegistry` | 16 个预设模型定义 |
| `ApiKeyStore` | API Key 本地持久化（~/.aicode/keys.json） |

## 适配器实现

### OpenAI 适配器（兼容 DeepSeek / Moonshot / 智谱）

```
请求格式：
POST /v1/chat/completions
{
  "model": "glm-4-flash",
  "messages": [{"role":"system","content":"..."}, {"role":"user","content":"..."}],
  "temperature": 0.7,
  "max_tokens": 4096,
  "stream": false
}

响应格式：
{
  "choices": [{"message": {"content": "..."}, "finish_reason": "stop"}],
  "usage": {"prompt_tokens": 100, "completion_tokens": 200}
}
```

### Claude 适配器

```
请求格式：
POST /v1/messages
Headers: x-api-key, anthropic-version: 2023-06-01
{
  "model": "claude-3-5-sonnet",
  "system": "系统提示",      ← Claude 独立参数
  "messages": [{"role":"user","content":"..."}],
  "max_tokens": 4096
}

响应格式：
{
  "content": [{"type":"text","text":"..."}],
  "usage": {"input_tokens": 100, "output_tokens": 200}
}
```

### Ollama 适配器

```
请求格式：
POST /api/chat
{
  "model": "llama3",
  "messages": [{"role":"user","content":"..."}],
  "stream": false
}
```

## API Key 管理

```
优先级：
1. 环境变量（ZHIPU_API_KEY / OPENAI_API_KEY / ...）
2. 本地文件（~/.aicode/keys.json）
3. 交互式输入（/key set <provider> <key>）
```

## 模型路由

```
/model glm-4-flash
  → LLMClientFactory.getClientForModel("glm-4-flash")
    → ModelRegistry 查询: glm-4-flash → provider=zhipu
    → 查询 ApiKeyStore: zhipu 有 key
    → 创建 OpenAIAdapter(key, "https://open.bigmodel.cn/api/paas/v4")
    → 后续调用走此 adapter
```

## 已知限制

- 无重试/退避机制
- 无速率限制处理
- ApiKeyStore 明文存储（未加密）
- 流式输出依赖各提供商的 SSE 协议实现
