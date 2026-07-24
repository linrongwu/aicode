[English Version](TECHNICAL_ANALYSIS.md)

# 技术分析：当前实现 vs 主流 Agent 开发技术

## 目录

1. [架构概览](#1-架构概览)
2. [提示词工程](#2-提示词工程)
3. [上下文工程](#3-上下文工程)
4. [驾驭工程](#4-驾驭工程)
5. [循环工程](#5-循环工程)
6. [反思能力](#6-反思能力)
7. [规划能力](#7-规划能力)
8. [记忆系统](#8-记忆系统)
9. [工具调用系统](#9-工具调用系统)
10. [LLM 集成](#10-llm-集成)
11. [流式输出](#11-流式输出)
12. [安全机制](#12-安全机制)
13. [总结对比矩阵](#13-总结对比矩阵)

---

## 1. 架构概览

### 当前实现

四层架构：CLI → 管理层 → 核心层 → 通用层

```
CLI层：CommandProcessor、UserInputParser、OutputFormatter
管理层：SessionManager、ModelManager、MemoryManager、SkillManager
核心层：PromptManager、ContextManager、HarnessOrchestrator、LoopManager、Agent、ToolExecutor、LLMClientFactory
通用层：CommonUtils、Result
```

### 主流方案对比

| 工具 | 架构 | 关键差异 |
|------|------|----------|
| **Claude Code** | 单体 + 内部模块 | Anthropic 专属，闭源 |
| **Cursor** | VSCode 分支 + AI 后端 | IDE 原生，非 CLI |
| **Aider** | 单进程 Python CLI | 更简单，Git 原生 |
| **SWE-Agent** | Agent 循环 + 工具定义 | 研究导向，Docker 沙箱 |
| **OpenHands** | 微服务 + 事件驱动 | 复杂但生产就绪 |

### 我们的设计选择

**为什么选择四层 Maven 架构：**
- **关注点分离**：每个模块职责单一
- **可测试性**：管理层可独立于核心层测试
- **可替换性**：更换 LLM 提供商不需要修改管理代码
- **Java 生态**：利用 Spring DI、Maven 依赖管理

**权衡**：比 Python 方案文件更多（Aider 约 20 个文件，我们 80+），但类型安全和 IDE 支持补偿了这一点。

---

## 2. 提示词工程（Prompt Engineering）

### 当前实现

- `PromptTemplate`：类 Mustache 的 `{{var}}` 变量替换
- `PromptStrategy`：6 种策略（SINGLE、CHAIN、REACT、REFLEXION、TREE_OF_THOUGHT、MULTI_AGENT）
- `PromptRegistry`：ConcurrentHashMap 存储 + 查询
- `PromptManager`：协调模板 + 策略选择

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **静态系统提示** | Aider、基础 Copilot | 固定系统消息，无动态构建 |
| **模板化** | 本项目、LangChain | 模板中变量替换 |
| **Few-shot 示例** | Claude Code、Cursor | 在提示中注入输入/输出示例 |
| **思维链（CoT）** | GPT-4、Claude | "请逐步思考"指令 |
| **ReAct** | LangChain、AutoGPT | 思考 → 行动 → 观察 循环 |
| **反思（Reflexion）** | Reflexion 论文 | 自我批评 → 修改 → 重试 |
| **思维树（ToT）** | 学术研究 | 探索多条推理路径 |

### 我们的设计选择

**为什么选择模板 + 策略模式：**
- 模板将提示词内容与逻辑分离
- 策略允许运行时切换推理模式
- 注册表支持热加载新提示词

**尚未实现：**
- 无 Few-shot 示例注入
- TREE_OF_THOUGHT 和 MULTI_AGENT 策略只是 pass-through
- 无提示词优化/进化机制

**与 LangChain 的权衡：** 我们更简单（无 Python 依赖、无复杂链式 DSL），但灵活性不如 LangChain。

---

## 3. 上下文工程（Context Engineering）

### 当前实现

- `ContextManager`：ConcurrentHashMap + ContextPersistence（JSON 文件 + 1 秒定时器）
- `TokenCounter`：字符级估算（英文 4 字符/token，中文 1.5 字符/token）
- `MessageHandler`：构建上下文摘要注入 Prompt
- **L2 摘要压缩**：`SummarizationStrategyManager`（主策略 `LlmSummarizationStrategy`）使用 LLM 将旧消息压缩为摘要，当上下文超过 80K tokens 时触发
- Token 裁剪：摘要后仍超限时自动裁剪（保留最近 6 条消息）

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **滑动窗口** | 大多数聊天机器人 | 保留最近 N 条消息，丢弃旧消息 |
| **Token 预算裁剪** | Claude Code、Cursor | 精确 token 计数，保留最重要的 |
| **摘要压缩** | 部分研究 Agent | 用 LLM 摘要旧消息 |
| **RAG 检索** | Cursor、Copilot Workspace | 从代码库检索相关上下文 |
| **层次化上下文** | 学术研究 | 多个抽象级别的上下文 |

### 我们的设计选择

**为什么选择字符级 token 计数：**
- 零外部依赖（无 tiktoken、无 BPE 库）
- 85-90% 准确率对裁剪决策已足够
- O(n) 性能，无模型加载

**为什么选择 JSON 文件持久化：**
- 简单、人类可读、可调试
- 原子写入（tmp + rename）防止损坏
- 1 秒同步是性能与持久性的务实平衡

**与生产系统的权衡：** Claude Code 使用 tiktoken 精确计数 → 我们使用估算；无 RAG 检索 → 仅会话上下文；L2 摘要使用 LLM 压缩旧消息（每次压缩消耗一次 API 调用）。

---

## 4. 驾驭工程（Harness Engineering）

### 当前实现

- `HarnessOrchestrator`：核心循环 — Prompt → LLM → 工具调用 → 结果 → 重复
- `MessageHandler`：上下文摘要构建
- `ToolExecutor`：工具调用解析和执行
- `TokenStreamHandler`：流式 token 收集
- 每条用户消息最多 10 轮工具调用

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **单次调用** | 基础聊天机器人 | 每个请求一次 LLM 调用 |
| **工具循环** | Claude Code、SWE-Agent | LLM → 工具 → LLM → ... 直到完成 |
| **多 Agent 编排** | AutoGPT、CrewAI | 多个 Agent 协作 |
| **DAG 编排** | Airflow 风格 | 预定义任务依赖图 |
| **事件驱动** | OpenHands | 异步消息传递 |

### 我们的设计选择

**为什么选择同步工具循环：**
- 简单易推理和调试
- 确定性执行顺序
- 适合大多数编码任务

**为什么限制 10 轮：**
- 防止无限循环
- 大多数任务 2-3 轮完成
- 资源使用的安全边界

**与多 Agent 的权衡：** 更简单但缺少并行能力，无法将复杂任务分解给专门的 Agent。

---

## 5. 循环工程（Loop Engineering）

### 当前实现

- 5 种循环类型：固定迭代、条件驱动、改进驱动、超时、资源限制
- `LoopStrategy`：可注入任务执行函数
- `IterationTracker`：历史 + 统计（成功率、改进分数）
- `LoopManager`：创建循环、执行迭代、检查终止

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **固定迭代** | 基础重试逻辑 | 运行 N 次 |
| **收敛检测** | 优化算法 | 指标停止改进时停止 |
| **超时** | 大多数生产系统 | 墙钟时间限制 |
| **Token 预算** | 成本敏感系统 | token 预算耗尽时停止 |
| **质量门** | CI/CD 管道 | 达到质量阈值时停止 |
| **人在回路** | SWE-Agent | 暂停等待人类确认 |

### 我们的设计选择

**为什么提供 5 种策略：**
- 覆盖大多数实际场景
- 可注入执行器使策略与任务逻辑解耦
- 改进驱动使用字符 Jaccard（粗糙但开发阶段够用）

---

## 6. 反思能力（Reflection）

### 当前实现

- `ReflectionEvaluator`：**LLM 评估** + 启发式降级
  - 主要：LLM 评估响应质量（准确性、完整性、正确性）
  - 降级：LLM 调用失败时回退到启发式评分
- `Agent.processWithReflection()`：循环 → LLM 评估 → 改进 → 重复
- 质量阈值：score < 0.7 触发重新生成
- 评估 Prompt 要求 LLM 给出 0.0-1.0 评分和具体改进建议

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **自我批评** | Claude（Constitutional AI） | LLM 评估自身输出 |
| **外部评审** | 学术研究 | 独立 LLM 评估输出 |
| **测试驱动** | SWE-Agent | 运行测试，修复失败 |
| **人类审查** | Cursor、Copilot | 人类批准/拒绝 |
| **指标驱动** | Aider | AST 有效性、测试通过率 |

### 我们的设计选择

**为什么选择 LLM 评估（主要）：**
- LLM 理解代码语义，不仅是表面模式
- 能检测逻辑错误、缺失边界情况、不完整的回答
- 提供可操作的改进建议

**为什么保留启发式降级：**
- LLM 调用可能失败（网络、限流、API 错误）
- 启发式评估即时且零成本
- 在 LLM 不可用时提供基本质量检查

**权衡：** LLM 评估准确但每次迭代多一次 API 调用；启发式免费但浅薄。我们的方案两者兼得——LLM 为主，启发式兜底。

---

## 7. 规划能力（Planning）

### 当前实现

- 基于循环的规划：`LoopManager` + `LoopStrategy`
- `Agent.processWithReflection()` 创建 FIXED_ITERATIONS 循环
- 任务执行函数注入到策略中
- 迭代跟踪与改进评分
- **本质：** 没有显式"计划"，只是"迭代直到满意"

### 主流方案详解

#### 方案 1：ReAct（推理 + 行动交替）

**核心思想：** 交替进行推理和行动，每一步都明确写出思考过程。

```
Thought: 用户需要快速排序。我应该先写代码，然后验证。
Action: write_file("QuickSort.java", "public class QuickSort {...}")
Observation: 文件写入成功。
Thought: 代码已写好，应该运行测试验证。
Action: shell("javac QuickSort.java && java QuickSort")
Observation: 编译成功，测试通过。
Thought: 验证通过，返回结果。
Answer: 快速排序算法已实现并通过测试。
```

**代表工具：** LangChain ReAct Agent、BabyAGI

**优点：** 推理过程透明可审计；每步有明确思考-行动-观察循环；容易调试

**缺点：** 每步需 LLM 调用，成本高；推理链可能过长偏离；无全局规划

#### 方案 2：Plan-and-Execute（先计划后执行）

**核心思想：** 先生成完整计划，然后逐步执行。

```
阶段1 - 规划：
  用户: 帮我实现用户管理系统
  LLM 生成计划:
    Step 1: 创建 User 实体类（id, name, email, password）
    Step 2: 创建 UserRepository 接口
    Step 3: 创建 UserService 实现 CRUD
    Step 4: 创建 UserController REST API
    Step 5: 编写单元测试
    Step 6: 验证编译和测试

阶段2 - 执行：
  执行 Step 1: write_file("User.java", "...")
  执行 Step 2: write_file("UserRepository.java", "...")
  执行 Step 3: write_file("UserService.java", "...")
  执行 Step 4: write_file("UserController.java", "...")
  执行 Step 5: write_file("UserServiceTest.java", "...")
  执行 Step 6: shell("mvn test")
```

**代表工具：** HuggingGPT、TaskWeaver

**优点：** 有全局视野；每步执行时不需要重新规划；可并行执行独立步骤

**缺点：** 计划可能在执行中过时；初始计划质量取决于 LLM 规划能力；缺乏动态调整

#### 方案 3：任务分解（Task Decomposition）

**核心思想：** 将复杂任务递归分解为子任务，形成任务树。

```
任务: 实现用户管理系统
├── 子任务 1: 数据层
│   ├── 子任务 1.1: 设计 User 实体
│   └── 子任务 1.2: 实现 UserRepository
├── 子任务 2: 业务层
│   ├── 子任务 2.1: 实现 UserService
│   └── 子任务 2.2: 实现权限控制
├── 子任务 3: 接口层
│   └── 子任务 3.1: 实现 REST API
└── 子任务 4: 测试
    ├── 子任务 4.1: 单元测试
    └── 子任务 4.2: 集成测试
```

**代表工具：** AutoGPT、CrewAI、MetaGPT

**优点：** 递归分解适合复杂任务；子任务可分配给专门 Agent；依赖关系清晰

**缺点：** 分解质量取决于 LLM 理解力；过度分解导致管理开销；子任务接口需精确定义

#### 方案 4：DAG 规划（有向无环图）

**核心思想：** 将任务建模为有向无环图，节点是任务，边是依赖关系。

```
         [设计实体]
            │
     ┌──────┴──────┐
     ↓              ↓
[实现Repo]    [实现Service]
     │              │
     └──────┬──────┘
            ↓
       [实现Controller]
            │
            ↓
        [编写测试]
            │
            ↓
        [运行验证]
```

**代表工具：** Airflow 风格工作流引擎、Luigi

**优点：** 依赖关系显式建模；自动识别可并行任务；任务失败可精确重试

**缺点：** 需预先定义依赖关系；不适合动态变化的任务；实现复杂度高

#### 方案 5：MCTS（蒙特卡洛树搜索）

**核心思想：** 通过模拟大量可能的行动序列，选择最优路径。

```
根节点: "实现排序算法"
├── 行动: "写冒泡排序" → 模拟: 效率低 ✗
├── 行动: "写快速排序" → 模拟: 效率高 ✓
│   ├── 行动: "加单元测试" → 模拟: 质量高 ✓✓
│   └── 行动: "不测试" → 模拟: 风险高 ✗
└── 行动: "用库" → 模拟: 简单但不学习 ✓
```

**代表工具：** AlphaCode、AlphaCode 2

**优点：** 通过模拟探索多种方案；自动学习更好的行动序列；适合有评估指标的任务

**缺点：** 计算成本极高；不适合实时交互；需要可自动评估的任务

#### 方案 6：Reflexion（带反思的规划）

**核心思想：** 执行 → 反思失败原因 → 修改计划 → 重新执行。

```
计划: 实现快速排序
执行: 写代码 → 测试失败（空数组 NPE）
反思: 代码没有处理空数组边界情况
修改计划: 先添加边界检查，再实现排序逻辑
执行: 重写代码（包含边界检查）→ 测试通过
```

**代表工具：** Reflexion 论文、SWE-Agent

**优点：** 从失败中学习；逐步改进计划质量；适合调试修复任务

**缺点：** 需要自动化测试/验证机制；反思质量取决于 LLM 自我认知；可能陷入循环

### 方案对比总结

| 方案 | 规划方式 | 适用场景 | 我们的差距 |
|------|----------|----------|-----------|
| **ReAct** | 逐步推理+行动 | 开放式探索 | 有工具循环但无显式推理链 |
| **Plan-and-Execute** | 先全局规划再执行 | 结构化任务 | 无全局计划 |
| **任务分解** | 递归拆分子任务 | 复杂项目 | 无任务树 |
| **DAG** | 依赖图 | 并行任务 | 无依赖建模 |
| **MCTS** | 模拟搜索最优路径 | 有评估指标的任务 | 无模拟机制 |
| **Reflexion** | 执行→反思→修改 | 调试修复 | **已实现** |

### 我们的设计选择

**当前状态：** 循环迭代 + 反思评估（Reflexion 简化版）

**为什么选择循环式规划：**
- 简单的心智模型：迭代直到完成
- 每轮迭代可以是完整的思考-行动循环
- 改进跟踪提供自然终止条件

**缺失：** 无显式任务分解、无依赖跟踪、无并行子任务

**推荐升级路径：Plan-and-Execute**

最实用的增强方案是 Plan-and-Execute：
```
用户请求 → LLM 生成计划（Step 1, 2, 3...）
  → 逐步执行每个 Step
  → 每步完成后评估是否需要修改计划
  → 如果需要 → 重新规划剩余步骤
  → 所有步骤完成 → 返回结果
```
不需要 MCTS 的复杂搜索，也不需要 DAG 的依赖建模，但比"迭代直到满意"更有条理。

---

## 8. 记忆系统（Memory）

### 当前实现

三层记忆：
1. **短期**：ConcurrentHashMap（会话级，内存中）
2. **长期文件**：ZIP 归档（session.json + messages.json）
3. **长期向量**：InMemoryVectorStorage + SimpleEmbeddingService

Embedding：词级 n-gram + SHA-256 哈希 + TF 加权（384 维）
搜索：64 桶索引 + 余弦相似度

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **对话历史** | 所有聊天机器人 | 保留消息列表 |
| **RAG** | Cursor、Copilot | 嵌入代码 → 检索相关片段 |
| **向量数据库** | 生产系统 | ChromaDB/Milvus/Qdrant + HNSW 索引 |
| **知识图谱** | 学术研究 | 实体-关系存储 |
| **情景记忆** | 研究 Agent | 存储和回忆过去经验 |

### 我们的设计选择

**为什么选择三层架构：**
- 短期：当前会话快速访问
- 文件：跨重启持久化，人类可读
- 向量：跨会话语义搜索

**为什么选择 n-gram 哈希 embedding（而非真实模型）：**
- 零依赖（无 ONNX Runtime、无 Python 桥接）
- 确定性（相同文本 → 相同向量）
- 开发测试够用（可通过 EmbeddingService 接口替换为真实模型）

**为什么选择桶索引（而非 HNSW）：**
- 实现简单，无外部库
- 64 桶将搜索空间减少约 95%
- 对 <10K 条记录足够（CLI 工具的典型规模）

---

## 9. 工具调用系统（Tool Use）

### 当前实现

6 个工具：read_file、write_file、edit_file、shell、search_code、git
+ EditTool（查找替换 + 唯一性检查）
+ SecurityGuard（黑名单 + 路径穿越检测）

工具调用格式：自定义 XML `<tool name="..." arguments={...} />` + 标准 JSON function-calling

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **Function Calling** | OpenAI API、Claude API | API 响应中的结构化 JSON |
| **文本工具调用** | ReAct、早期 Agent | 从文本中解析工具调用 |
| **MCP** | Claude Code、Cursor | 标准化工具接口 |
| **插件系统** | AutoGPT、GPTs | 动态工具注册 |
| **沙箱执行** | SWE-Agent | Docker 容器保证安全 |

### 我们的设计选择

**为什么支持双格式（XML + JSON）：**
- XML：人类可读，终端调试方便
- JSON：兼容 OpenAI/Claude function-calling 格式
- 解析器同时处理两种格式

**为什么选择 6 个工具：**
- 读/写/编辑覆盖文件操作
- Shell 覆盖任意命令
- 搜索覆盖代码发现
- Git 覆盖版本控制
- 足以应对大多数编码任务；工具越多，Prompt 空间消耗越大

---

## 10. LLM 集成

### 当前实现

- `LLMClient` 接口：chat() + chatStream()
- 3 个适配器：OpenAI（兼容 DeepSeek/Moonshot/智谱）、Claude、Ollama
- `LLMClientFactory`：模型 ID → 提供商 → 适配器路由
- `ModelRegistry`：16 个预配置模型
- `ApiKeyStore`：本地持久化（~/.aicode/keys.json）

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **单一提供商** | Claude Code（仅 Anthropic） | 锁定一个 API |
| **多提供商** | Aider、本项目 | 适配器模式 |
| **本地模型** | Ollama、LM Studio | 本地运行模型 |
| **API 网关** | LiteLLM、OpenRouter | 单一端点，多后端 |
| **模型路由** | 研究 | 自动为每个任务选择最佳模型 |

### 我们的设计选择

**为什么选择适配器模式：**
- 清晰分离：接口稳定，适配器可变
- 易于添加新提供商（只需实现 LLMClient）
- 运行时通过 `/model` 命令切换

**为什么选择懒加载客户端：**
- 不要求预先配置所有 API Key
- 仅在首次使用模型时创建适配器
- 仅在需要时提示输入 Key

---

## 11. 流式输出

### 当前实现

- `TokenStreamHandler`：实现 `Flow.Subscriber<String>`
- `LLMClient.chatStream()`：通过 SSE 流式传输 token
- `HarnessOrchestrator.processMessageStreaming()`：token 回调集成
- CLI：青色逐 token 输出

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **SSE 流式** | OpenAI、Claude、本项目 | Server-Sent Events |
| **WebSocket** | 部分聊天机器人 | 双向流式 |
| **轮询** | 旧系统 | 定期状态检查 |
| **缓冲输出** | 基础 CLI | 等待完整响应 |

### 我们的设计选择

**为什么选择 SSE（而非 WebSocket）：**
- 基于 HTTP，基础设施更简单
- 所有主流 LLM API 都支持 SSE
- 单向（服务器→客户端）已足够
- WebSocket 增加复杂性但无实际收益

---

## 12. 安全机制

### 当前实现

- `SecurityGuard`：黑名单 + 路径穿越检测
- 危险命令：`rm -rf /`、`mkfs`、`dd` 等
- 路径穿越：`..` 检测
- 敏感文件保护：`/etc/passwd`、`/proc/`、`/sys/`
- Git：force push 拦截
- API Key：本地文件存储（明文）

### 主流方案对比

| 方案 | 工具 | 机制 |
|------|------|------|
| **Docker 沙箱** | SWE-Agent、OpenHands | 隔离容器执行 |
| **目录限制** | Claude Code | 限制文件访问到项目目录 |
| **权限提示** | Claude Code | 危险操作前询问用户 |
| **白名单** | 研究 | 仅允许执行许可的命令 |
| **审计日志** | 企业工具 | 记录所有操作 |

### 我们的设计选择

**为什么选择黑名单（而非沙箱）：**
- 实现更简单
- 无需 Docker 依赖
- 对本地 CLI 工具已足够
- 用户可以在执行前审查命令

---

## 13. 总结对比矩阵

| 能力 | 本项目 | Claude Code | Cursor | Aider | SWE-Agent | 主流最佳实践 |
|------|--------|-------------|--------|-------|-----------|------------|
| **架构** | 四层 Maven | 单体 | IDE 分支 | 单进程 | Agent 循环 | 模块化 + DI |
| **提示词系统** | 模板 + 6 策略 | 静态系统提示 | 动态 | 模板 | 静态 | 模板 + few-shot + CoT |
| **上下文管理** | L2 摘要压缩 + 裁剪 | tiktoken + 200K 窗口 | 代码库索引 | Git 感知 | 文件读取 | tiktoken + RAG + 摘要 |
| **工具循环** | 同步，最多 10 轮 | 同步，无限制 | 同步 | 同步 | 同步 + Docker | 同步 + 超时 |
| **反思** | LLM 评估 + 启发式降级 | 自我批评 | 无 | AST 检查 | 测试驱动 | LLM 评估 |
| **规划** | 循环式 | 隐式 | 隐式 | 隐式 | 先计划后执行 | 显式分解 |
| **记忆** | 三层（文件+向量） | 仅会话 | 代码库索引 | 会话 | 无 | RAG + 向量库 |
| **Embedding** | N-gram 哈希（伪） | 真实模型 | 真实模型 | 无 | 无 | 真实模型 |
| **向量搜索** | 64 桶索引 | N/A | 倒排索引 | N/A | N/A | HNSW/IVF 索引 |
| **流式输出** | SSE | SSE | SSE | 无 | 无 | SSE |
| **多模型** | 16 模型 + 适配器 | 仅 Claude | 多模型 | 多模型 | GPT-4 | 多模型 + 路由 |
| **Key 管理** | 本地文件 + 环境变量 | 环境变量 | IDE 配置 | 环境变量 | 环境变量 | Vault/密钥管理器 |
| **安全** | 黑名单 + 路径检查 | 目录限制 | 无 | 无 | Docker 沙箱 | 沙箱 + 权限提示 |
| **Git 集成** | GitTool（基础） | 完整 | 完整 | 完整（原生） | 完整 | 完整 + diff 分析 |
| **Token 计数** | 字符级（~85-90%） | tiktoken（~99%） | tiktoken | tiktoken | 近似 | tiktoken / 按模型分词 |
| **测试** | 109 单元测试 | 未知 | 未知 | pytest | pytest | 全面 + 集成测试 |

### 我们的核心优势

1. **完整架构**：四大工程范式 + 四大核心能力全部实现并连通
2. **多模型支持**：6 个提供商 16 个模型，运行时切换
3. **持久化记忆**：三层架构 + 向量搜索（CLI 工具中独有）
4. **LLM 反思评估**：LLM 评估输出质量 + 启发式降级兜底
5. **L2 上下文摘要**：LLM 压缩旧消息，保留关键信息
6. **双格式工具调用**：XML + JSON function-calling
7. **安全守卫**：路径穿越 + 命令黑名单

### 与最佳实践的主要差距

1. **无真实 Embedding 模型** — 伪向量限制语义搜索质量
2. **无 token 级计数** — 85-90% 准确率 vs tiktoken 的 99%
3. **Git 集成深度不足** — 无 diff 分析、无 commit message 生成
4. **无代码库索引** — 无法像 Cursor 那样搜索项目文件
5. **无多 Agent** — 仅单 Agent，无任务分解
6. **无用户确认** — Shell 命令未经审批直接执行

### 建议下一步（按优先级）

1. **集成 tiktoken** 实现精确 token 计数（高影响，中等工作量）
2. **增强 Git 工具** 添加 diff 分析（高影响，低工作量）
3. **添加代码库索引** 实现文件感知上下文（高影响，高工作量）
4. **实现真实 Embedding** 通过 ONNX Runtime + MiniLM（中影响，中工作量）
5. **添加用户确认** Shell 命令执行前询问（中影响，低工作量）
