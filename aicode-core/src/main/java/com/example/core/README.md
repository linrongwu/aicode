# aicode-core 模块说明

AI Agent 核心引擎，实现四大工程范式与核心能力。

## 包结构

- `com.example.core.prompt` - 提示词工程（模板、策略、注册表）
- `com.example.core.context` - 上下文工程（上下文管理、消息、Token计数、持久化）
- `com.example.core.harness` - 驾驭工程（编排器、消息处理、流式输出）
- `com.example.core.loop` - 循环工程（循环管理、迭代跟踪、策略模式）
- `com.example.core.agent` - Agent核心（反思评估、协调器）
- `com.example.core.tool` - 工具系统（6个工具、安全守卫、调用解析）
- `com.example.core.llm` - LLM适配器（OpenAI/Claude/Ollama、模型路由、API Key管理）
