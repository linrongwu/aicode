[English Version](LOOP_ENGINEERING.md)

# 循环工程（Loop Engineering）

## 概述

循环系统（Loop System）提供了一个灵活的迭代框架，用于执行重复性任务。它支持 5 种循环类型（固定迭代、基于条件、基于改进、基于超时、基于资源），跟踪迭代历史并计算统计信息。循环系统被 Agent 的反思机制使用，也可以扩展用于自主任务执行。

## 组件

```
┌─────────────────────────────────────────────────────────────┐
│                      LoopManager                            │
│  loops: ConcurrentHashMap<String, Loop>                     │
│  iterationTracker: IterationTracker                         │
│                                                             │
│  createLoop(name, type, config, taskExecutor)               │
│  executeIteration(loopId, config) → IterationResult         │
│  shouldContinue(loopId) → boolean                           │
│  getStats(loopId) → LoopStats                               │
├─────────────────────────────────────────────────────────────┤
│                        Loop                                 │
│  id: UUID                                                   │
│  name: String                                               │
│  type: LoopType                                             │
│  config: Map<String, Object>                                │
│  status: LoopStatus                                         │
│  iterations: List<Iteration>（同步）                        │
│  strategy: LoopStrategy                                     │
├─────────────────────────────────────────────────────────────┤
│                     LoopStrategy                            │
│  taskExecutor: Function<IterationConfig, String>            │
│                                                             │
│  executeIteration(iteration, loop) → IterationResult        │
│  shouldContinue(loop) → boolean                             │
│  computeImprovement(prev, current) → double                 │
├─────────────────────────────────────────────────────────────┤
│                   IterationTracker                          │
│  iterationHistory: ConcurrentHashMap<String, List<Iteration>>│
│                                                             │
│  trackIteration(iteration)                                  │
│  getStats(loopId) → LoopStats                               │
├─────────────────────────────────────────────────────────────┤
│                     Iteration                               │
│  id: UUID                                                   │
│  loopId: String                                             │
│  config: IterationConfig                                    │
│  result: IterationResult                                    │
│  startTime / endTime: long                                  │
│  improvement: double                                        │
├─────────────────────────────────────────────────────────────┤
│                    LoopStats                                │
│  totalIterations / successfulIterations / failedIterations  │
│  successRate: double                                        │
└─────────────────────────────────────────────────────────────┘
```

## 5 种循环类型

```
┌───────────────────────────────────────────────────────────────┐
│                    Loop.LoopType                               │
├───────────────────┬───────────────────────────────────────────┤
│ FIXED_ITERATIONS  │ 精确运行 N 次                              │
│                   │ 配置: {"max_iterations": N}                │
│                   │ 继续条件: count < max_iterations           │
├───────────────────┼───────────────────────────────────────────┤
│ CONDITION_BASED   │ 当 status == RUNNING 时运行               │
│                   │ 配置: {}                                   │
│                   │ 继续条件: loop.status == RUNNING           │
├───────────────────┼───────────────────────────────────────────┤
│ IMPROVEMENT_BASED │ 运行直到改进 < 阈值                       │
│                   │ 配置: {"improvement_threshold": 0.01}     │
│                   │ 继续条件: improvement > threshold          │
├───────────────────┼───────────────────────────────────────────┤
│ TIMEOUT_BASED     │ 运行直到时间限制                           │
│                   │ 配置: {"start_time": ms, "timeout_ms":ms} │
│                   │ 继续条件: elapsed < timeout_ms             │
├───────────────────┼───────────────────────────────────────────┤
│ RESOURCE_BASED    │ 运行直到 Token 预算耗尽                    │
│                   │ 配置: {"max_tokens": N,                    │
│                   │         "tokens_per_iteration": M}        │
│                   │ 继续条件: used < max_tokens               │
└───────────────────┴───────────────────────────────────────────┘
```

## 循环执行流程

```
Agent.processWithReflection(sessionId, userMessage, maxIterations=3)
    │
    ▼
LoopManager.createLoop("reflection-session1", FIXED_ITERATIONS, {"max_iterations": 3})
    │
    ├──► new Loop()
    ├──► loop.setStrategy(new LoopStrategy(taskExecutor))
    ├──► loops.put(loopId, loop)
    │
    ▼
while (loopManager.shouldContinue(loop.getId())) {
    │
    ├──► shouldContinue() → true（0 < 3）
    │
    ├──► executeIteration(loopId, config)
    │       │
    │       ├──► new Iteration()
    │       ├──► strategy.executeIteration(iteration, loop)
    │       │       │
    │       │       └──► runTask(iteration)
    │       │               │
    │       │               └──► taskExecutor.apply(config)
    │       │                       │
    │       │                       └──► harnessOrchestrator.processMessage(sessionId, input)
    │       │
    │       ├──► IterationResult.success(id, output)
    │       ├──► iteration.setEndTime(now)
    │       ├──► iteration.setResult(result)
    │       ├──► loop.iterations.add(iteration)
    │       └──► iterationTracker.trackIteration(iteration)
    │
    ├──► reflectionEvaluator.evaluate(userMessage, lastResponse)
    │       │
    │       └──► if !needsImprovement: break
    │
    └──► 循环继续...
}
```

## 改进计算

```
┌──────────────────────────────────────────────────────┐
│         LoopStrategy.computeImprovement()            │
├──────────────────────────────────────────────────────┤
│ 输入: prev = "def sort(arr): ...",                    │
│        current = "def quicksort(arr): ... improved"  │
│                                                      │
│ 步骤 1: 长度比率                                      │
│   lengthRatio = min(35, 40) / max(35, 40)           │
│             = 35 / 40 = 0.875                        │
│                                                      │
│ 步骤 2: 字符 Jaccard 相似度                           │
│   prevChars = {d, e, f, s, o, r, t, (, a, r, ), ...}│
│   currChars = {d, e, f, q, u, i, c, k, s, o, r, ..}│
│   intersection = {d, e, f, s, o, r, t, a, r, ...}   │
│   union = 所有唯一字符                                │
│   jaccard = |intersection| / |union|                 │
│                                                      │
│ 步骤 3: 改进分数                                     │
│   improvement = (1.0 - jaccard) * 0.5               │
│               + lengthRatio * 0.5                    │
│                                                      │
│ 输出: 0.0 ~ 1.0（越高 = 越不同/改进越大）            │
└──────────────────────────────────────────────────────┘
```

## 迭代跟踪

```
LoopManager.executeIteration()
    │
    ├──► Iteration(loopId, config, startTime)
    │
    ├──► strategy.executeIteration(iteration, loop)
    │
    ├──► IterationResult
    │
    ├──► iteration.endTime = now
    │
    ├──► loop.iterations.add(iteration)  // 同步
    │
    └──► iterationTracker.trackIteration(iteration)
            │
            └──► iterationHistory.computeIfAbsent(loopId, ...)
                    .add(iteration)
```

## 统计信息

```
IterationTracker.getStats(loopId)
    │
    ├──► iterations = iterationHistory.get(loopId)
    │
    ├──► totalIterations = iterations.size()
    ├──► successfulIterations = count(iteration.isSuccess())
    ├──► failedIterations = total - successful
    ├──► successRate = successful / total
    │
    └──► LoopStats {
            totalIterations: 3,
            successfulIterations: 2,
            failedIterations: 1,
            successRate: 0.667
        }
```

## 已知限制

1. **无循环持久化** — 循环在重启后丢失；无序列化
2. **改进指标过于简单** — 字符级 Jaccard，非语义级
3. **无自适应参数** — 循环配置在创建时固定；运行中无法调整
4. **基于条件的循环无终止机制** — 完全依赖外部状态变化
5. **无并行迭代** — 迭代在循环内顺序执行
6. **基于资源的循环使用 Token 估算** — 使用 `tokens_per_iteration * count`，非实际使用量
7. **无循环取消** — 无 API 取消正在运行的循环
8. **无循环回调** — 无迭代前/后操作的钩子
9. **无循环嵌套** — 循环不能包含子循环
10. **IterationTracker 无限增长** — 不清理旧的迭代历史
