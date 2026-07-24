# AI Code Agent

> 智能 AI 辅助编程工具 — 基于四大工程范式与四大核心能力

## 项目简介

AI Code Agent 是一个智能的 AI 辅助编程工具，实现了完整的 Agent 架构：

**四大工程范式：** 提示词工程 · 上下文工程 · 驾驭工程 · 循环工程

**四大核心能力：** 反思 · 规划 · 记忆 · 工具调用

## 技术栈

- **语言**: Java 17
- **构建**: Maven 3.9+
- **框架**: Spring Framework 6.1.0 (Core/Context/Beans)
- **CLI**: JLine 3.24
- **JSON**: Jackson 2.16
- **日志**: SLF4J + Logback
- **代码简化**: Lombok 1.18.46

## 项目结构

```
aicode/
├── aicode-common/          # 通用模块（工具类、公共模型）
├── aicode-core/            # 核心引擎
│   ├── prompt/             # 提示词工程（模板 + 策略）
│   ├── context/            # 上下文工程（消息管理 + Token计数）
│   ├── harness/            # 驾驭工程（编排器 + 工具循环）
│   ├── loop/               # 循环工程（5种循环策略 + 迭代跟踪）
│   ├── agent/              # Agent核心（反思评估 + 协调器）
│   ├── tool/               # 工具系统（6个工具 + 安全守卫）
│   └── llm/                # LLM适配器（OpenAI/Claude/Ollama/智谱）
├── aicode-management/      # 管理模块
│   ├── model/              # 模型管理（多模型切换）
│   ├── session/            # 会话管理（多会话）
│   ├── skill/              # Skill管理（内置/自定义）
│   ├── memory/             # 记忆系统（短期/文件/向量）
│   └── config/             # 配置管理
└── aicode-cli/             # CLI交互模块
    └── interaction/        # 命令解析 + 输出格式化
```

## 功能特性

### 支持的模型（16个）

| 提供商 | 模型 |
|--------|------|
| 智谱 | glm-4-flash（默认）, glm-4, glm-4-air, glm-4-plus |
| OpenAI | gpt-4, gpt-4o, gpt-4o-mini, gpt-3.5-turbo |
| DeepSeek | deepseek-chat, deepseek-coder |
| Claude | claude-3-5-sonnet, claude-3-opus |
| Moonshot | moonshot-v1-8k |
| Ollama | llama3, codellama, qwen2（本地，无需Key） |

### 工具系统（6个）

| 工具 | 功能 |
|------|------|
| read_file | 读取文件内容 |
| write_file | 写入文件 |
| edit_file | 精确编辑（查找替换） |
| shell | 执行Shell命令 |
| search_code | 代码搜索（正则） |
| git | Git操作（status/diff/add/commit等） |

### 核心能力

- **流式输出**: 逐token实时输出
- **反思循环**: 自我评估 + 迭代改进
- **Token管理**: 上下文裁剪防超限
- **安全沙箱**: 危险命令拦截 + 路径穿越保护
- **API Key管理**: 本地持久化，首次使用自动提示

## 快速开始

### 编译

```bash
mvn clean compile
```

### 配置 API Key

```bash
# 方式1：环境变量
export ZHIPU_API_KEY=你的智谱密钥

# 方式2：启动后通过命令配置
/key set zhipu 你的智谱密钥
```

### 运行

```bash
java -jar aicode-cli/target/aicode-cli-1.0.0-SNAPSHOT.jar
```

### CLI 命令

```
/help                  帮助
/status                当前状态
/models                列出模型
/model <id>            切换模型
/new <name>            新建会话
/switch <name>         切换会话
/list                  列出会话
/delete <name>         删除会话
/key list              查看Key状态
/key set <provider> <key>  配置Key
/skill list            列出Skill
/exit                  退出
```

## 技术文档

所有文档均提供中英文双语版本：

| 主题 | English | 中文 |
|------|---------|------|
| 架构总览 | [ARCHITECTURE.md](docs/ARCHITECTURE.md) | [ARCHITECTURE_zh.md](docs/ARCHITECTURE_zh.md) |
| 提示词工程 | [PROMPT_ENGINEERING.md](docs/PROMPT_ENGINEERING.md) | [PROMPT_ENGINEERING_zh.md](docs/PROMPT_ENGINEERING_zh.md) |
| 上下文工程 | [CONTEXT_ENGINEERING.md](docs/CONTEXT_ENGINEERING.md) | [CONTEXT_ENGINEERING_zh.md](docs/CONTEXT_ENGINEERING_zh.md) |
| 驾驭工程 | [HARNESS_ENGINEERING.md](docs/HARNESS_ENGINEERING.md) | [HARNESS_ENGINEERING_zh.md](docs/HARNESS_ENGINEERING_zh.md) |
| 循环工程 | [LOOP_ENGINEERING.md](docs/LOOP_ENGINEERING.md) | [LOOP_ENGINEERING_zh.md](docs/LOOP_ENGINEERING_zh.md) |
| 反思能力 | [REFLECTION.md](docs/REFLECTION.md) | [REFLECTION_zh.md](docs/REFLECTION_zh.md) |
| 规划能力 | [PLANNING.md](docs/PLANNING.md) | [PLANNING_zh.md](docs/PLANNING_zh.md) |
| 记忆系统 | [MEMORY.md](docs/MEMORY.md) | [MEMORY_zh.md](docs/MEMORY_zh.md) |
| 工具调用 | [TOOL_USE.md](docs/TOOL_USE.md) | [TOOL_USE_zh.md](docs/TOOL_USE_zh.md) |
| LLM适配器 | [LLM_ADAPTERS.md](docs/LLM_ADAPTERS.md) | [LLM_ADAPTERS_zh.md](docs/LLM_ADAPTERS_zh.md) |
| CLI命令 | [CLI_COMMANDS.md](docs/CLI_COMMANDS.md) | [CLI_COMMANDS_zh.md](docs/CLI_COMMANDS_zh.md) |
| 目录索引 | [INDEX.md](docs/INDEX.md) | [INDEX_zh.md](docs/INDEX_zh.md) |
| 技术分析 | [TECHNICAL_ANALYSIS.md](docs/TECHNICAL_ANALYSIS.md) | [TECHNICAL_ANALYSIS_zh.md](docs/TECHNICAL_ANALYSIS_zh.md) |
| Token分析 | [TOKEN_ESTIMATION.md](docs/TOKEN_ESTIMATION.md) | [TOKEN_ESTIMATION_zh.md](docs/TOKEN_ESTIMATION_zh.md) |
| 自动模型选择 | [AUTO_MODEL_SELECTION.md](docs/AUTO_MODEL_SELECTION.md) | [AUTO_MODEL_SELECTION_zh.md](docs/AUTO_MODEL_SELECTION_zh.md) |
| 测试用例 | [TEST_CASES.md](docs/TEST_CASES.md) | [TEST_CASES_zh.md](docs/TEST_CASES_zh.md) |
| 手动测试 | [MANUAL_TEST_GUIDE.md](docs/MANUAL_TEST_GUIDE.md) | [MANUAL_TEST_GUIDE_zh.md](docs/MANUAL_TEST_GUIDE_zh.md) |
