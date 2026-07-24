[English Version](PLANNING.md)

# 规划系统（Planning System）

## 概述

AI Code Agent 中的规划系统使用循环（Loop）基础设施来分解和迭代执行任务。它并非一个独立的规划模块，而是利用 `LoopManager` 配合可配置的策略来规划多步骤任务。每次迭代代表一个规划步骤，循环的终止条件控制着计划何时完成。

## 架构

```
┌─────────────────────────────────────────────────────────────┐
│                       Agent                                  │
│                                                              │
│  process(sessionId, userMessage)                             │
│    └─► 简单单次执行: 仅 HarnessOrchestrator                   │
│                                                              │
│  processWithReflection(sessionId, userMessage, maxIter)      │
│    └─► 基于循环的规划，带质量反馈                             │
│                                                              │
│  buildReflectionInput(sessionId, userMessage, loop)          │
│    └─► 决定下一次迭代的输入                                   │
├─────────────────────────────────────────────────────────────┤
│                     LoopManager                              │
│  createLoop(name, type, config)                              │
│    └─► 创建规划"阶段"                                        │
│                                                              │
│  executeIteration(loopId, config)                            │
│    └─► 执行一个规划步骤                                      │
│                                                              │
│  shouldContinue(loopId)                                      │
│    └─► 判断是否需要更多规划                                   │
├─────────────────────────────────────────────────────────────┤
│                     LoopStrategy                             │
│  taskExecutor: Function<IterationConfig, String>             │
│    └─► 实际的"计划执行"函数                                   │
│                                                              │
│  executeIteration(iteration, loop)                           │
│    └─► 根据 LoopType 分发                                    │
├─────────────────────────────────────────────────────────────┤
│                 HarnessOrchestrator                          │
│  processMessage(sessionId, userMessage)                      │
│    └─► 每个规划步骤都经过完整的 LLM 循环                     │
└─────────────────────────────────────────────────────────────┘
```

## 作为循环执行的规划

```
任务: "Implement a REST API with CRUD operations"

Agent.processWithReflection(sessionId, task, maxIterations=5)
    │
    ▼
┌─ 迭代 1（规划阶段 1）──────────────────────────────────────┐
│  输入: "Implement a REST API with CRUD operations"          │
│                                                              │
│  HarnessOrchestrator 通过 LLM 处理：                        │
│    LLM 决定：                                               │
│    1. 创建 User.java 实体                                   │
│    2. 创建 UserRepository.java                              │
│    3. 创建 UserService.java                                 │
│    4. 创建 UserController.java                              │
│                                                              │
│  调用的工具:                                                 │
│    <tool name="write_file" arguments={"file_path":          │
│      "src/main/java/com/example/User.java", ...} />        │
│    <tool name="write_file" arguments={"file_path":          │
│      "src/main/java/com/example/UserRepository.java", ...} />│
│                                                              │
│  响应: "I've created the basic REST API structure."         │
│                                                              │
│  反思: score=0.6（过短，缺少测试）                          │
│  → needsImprovement = true                                  │
└──────────────────────────────────────────────────────────────┘
    │
    ▼
┌─ 迭代 2（规划阶段 2）──────────────────────────────────────┐
│  输入: "Previous response had issues:                       │
│          - Response too short                                │
│          - Low keyword coverage                              │
│          Please provide a better response for:              │
│          Implement a REST API with CRUD operations"         │
│                                                              │
│  LLM 补充:                                                   │
│    - UserServiceTest.java                                   │
│    - Application.java（主类）                                │
│    - Controller 中的错误处理                                 │
│                                                              │
│  调用的工具:                                                 │
│    <tool name="write_file" arguments={...} />               │
│    <tool name="shell" arguments={"command": "mvn compile"} />│
│                                                              │
│  响应: "I've enhanced the REST API with tests and..."       │
│                                                              │
│  反思: score=0.88                                            │
│  → needsImprovement = false，退出循环                        │
└──────────────────────────────────────────────────────────────┘
```

## 规划策略

### 固定迭代规划

```
LoopType: FIXED_ITERATIONS
配置: {"max_iterations": N}

规划阶段：
  阶段 1: 理解需求 → LLM 分析
  阶段 2: 设计架构 → LLM 设计
  阶段 3: 实现核心 → 工具调用（写文件）
  阶段 4: 添加测试 → 工具调用（写测试）
  阶段 5: 审查和优化 → LLM 审查 + 修复
```

### 基于改进的规划

```
LoopType: IMPROVEMENT_BASED
配置: {"improvement_threshold": 0.05}

规划直到质量停止改进：
  迭代 1: score = 0.5 → improvement = 0.0
  迭代 2: score = 0.7 → improvement = 0.2（继续）
  迭代 3: score = 0.85 → improvement = 0.15（继续）
  迭代 4: score = 0.87 → improvement = 0.02 < threshold → 停止
```

### 基于资源的规划

```
LoopType: RESOURCE_BASED
配置: {"max_tokens": 50000, "tokens_per_iteration": 4000}

预算跟踪：
  迭代 1: 使用 4000 tokens（剩余: 46000）
  迭代 2: 使用 8000 tokens（剩余: 42000）
  ...
  迭代 12: 使用 48000 tokens（剩余: 2000）
  迭代 13: 将超出预算 → 停止
```

## 任务分解流程

```
用户请求
    │
    ▼
Agent.processWithReflection()
    │
    ├──► 创建循环
    │
    ├──► 迭代 1: LLM 接收原始请求
    │       │
    │       ├──► LLM 分析并创建计划
    │       ├──► 工具执行计划步骤
    │       └──► 返回部分结果
    │
    ├──► 反思: 评估完整性
    │       │
    │       ├──► 缺失: 错误处理、测试
    │       └──► 生成改进提示
    │
    ├──► 迭代 2: LLM 接收提示
    │       │
    │       ├──► LLM 补充缺失组件
    │       ├──► 工具创建额外文件
    │       └──► 返回更完整的结果
    │
    ├──► 反思: 质量合格
    │
    └──► 返回最终结果
```

## 规划的循环配置

```java
// 规划配置
Map<String, Object> config = Map.of(
    "max_iterations", 5,              // 最大规划阶段数
    "improvement_threshold", 0.05,    // 改进 < 5% 时停止
    "max_tokens", 100000,             // Token 预算
    "tokens_per_iteration", 4000      // 每阶段估算 Token 数
);

// 创建规划循环
Loop loop = loopManager.createLoop(
    "plan-" + sessionId,
    Loop.LoopType.FIXED_ITERATIONS,
    config
);

// 注入任务执行器
loop.getStrategy().setTaskExecutor(config -> {
    return harnessOrchestrator.processMessage(sessionId, planInput);
});
```

## 已知限制

1. **无正式的规划表示** — 计划隐含在 LLM 响应中；无结构化计划对象
2. **无依赖跟踪** — 无法强制"设计先于实现"
3. **无回滚机制** — 如果规划阶段失败，无法撤销工具操作
4. **无并行规划阶段** — 所有迭代顺序执行
5. **无计划持久化** — 计划仅存在于 LLM 上下文中；重启后丢失
6. **无用户审批门控** — 所有规划阶段自动执行
7. **反思是唯一的质量门控** — 无外部验证
8. **Token 预算是估算的** — 不按每次迭代跟踪实际 LLM 使用量
9. **无计划模板** — 每个计划都由 LLM 从头生成
10. **限于单会话** — 规划不能跨越多个会话
