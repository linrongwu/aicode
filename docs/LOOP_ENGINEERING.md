[中文版本](LOOP_ENGINEERING_zh.md)

# Loop Engineering

## Overview

The Loop system provides a flexible iteration framework for executing repetitive tasks. It supports 5 loop types (fixed iterations, condition-based, improvement-based, timeout-based, resource-based), tracks iteration history, and computes statistics. The loop system is used by the Agent's reflection mechanism and can be extended for autonomous task execution.

## Components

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
│  iterations: List<Iteration> (synchronized)                 │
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

## 5 Loop Types

```
┌───────────────────────────────────────────────────────────────┐
│                    Loop.LoopType                              │
├───────────────────┬───────────────────────────────────────────┤
│ FIXED_ITERATIONS  │ Runs exactly N times                      │
│                   │ Config: {"max_iterations": N}             │
│                   │ Continue: count < max_iterations          │
├───────────────────┼───────────────────────────────────────────┤
│ CONDITION_BASED   │ Runs while status == RUNNING              │
│                   │ Config: {}                                │
│                   │ Continue: loop.status == RUNNING          │
├───────────────────┼───────────────────────────────────────────┤
│ IMPROVEMENT_BASED │ Runs until improvement < threshold        │
│                   │ Config: {"improvement_threshold": 0.01}   │
│                   │ Continue: improvement > threshold         │
├───────────────────┼───────────────────────────────────────────┤
│ TIMEOUT_BASED     │ Runs until time limit                      │
│                   │ Config: {"start_time": ms, "timeout_ms":ms}│
│                   │ Continue: elapsed < timeout_ms            │
├───────────────────┼───────────────────────────────────────────┤
│ RESOURCE_BASED    │ Runs until token budget exhausted          │
│                   │ Config: {"max_tokens": N,                 │
│                   │         "tokens_per_iteration": M}        │
│                   │ Continue: used < max_tokens               │
└───────────────────┴───────────────────────────────────────────┘
```

## Loop Execution Flow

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
    ├──► shouldContinue() → true (0 < 3)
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
    ├──► reflectionManager.evaluate(userMessage, lastResponse, model)
    │       │
    │       └──► if !needsImprovement: break
    │
    └──► Loop continues...
}
```

## Improvement Computation

```
┌──────────────────────────────────────────────────────┐
│         LoopStrategy.computeImprovement()            │
├──────────────────────────────────────────────────────┤
│ Input: prev = "def sort(arr): ...",                   │
│        current = "def quicksort(arr): ... improved"  │
│                                                      │
│ Step 1: Length ratio                                  │
│   lengthRatio = min(35, 40) / max(35, 40)           │
│             = 35 / 40 = 0.875                        │
│                                                      │
│ Step 2: Character Jaccard similarity                  │
│   prevChars = {d, e, f, s, o, r, t, (, a, r, ), ...}│
│   currChars = {d, e, f, q, u, i, c, k, s, o, r, ..}│
│   intersection = {d, e, f, s, o, r, t, a, r, ...}   │
│   union = all unique chars                            │
│   jaccard = |intersection| / |union|                 │
│                                                      │
│ Step 3: Improvement score                             │
│   improvement = (1.0 - jaccard) * 0.5               │
│               + lengthRatio * 0.5                    │
│                                                      │
│ Output: 0.0 ~ 1.0 (higher = more different/improved)│
└──────────────────────────────────────────────────────┘
```

## Iteration Tracking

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
    ├──► loop.iterations.add(iteration)  // synchronized
    │
    └──► iterationTracker.trackIteration(iteration)
            │
            └──► iterationHistory.computeIfAbsent(loopId, ...)
                    .add(iteration)
```

## Statistics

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

## Known Limitations

1. **No loop persistence** - Loops lost on restart; no serialization
2. **Improvement metric is simple** - Character-level Jaccard, not semantic
3. **No adaptive parameters** - Loop config fixed at creation; can't adjust mid-run
4. **Condition-based loop has no termination** - Depends entirely on external status changes
5. **No parallel iterations** - Iterations execute sequentially within a loop
6. **Resource-based loop is token-estimated** - Uses `tokens_per_iteration * count`, not actual usage
7. **No loop cancellation** - No API to cancel a running loop
8. **No loop callbacks** - No hook for pre/post iteration actions
9. **No loop nesting** - Loops can't contain sub-loops
10. **IterationTracker grows unbounded** - No cleanup of old iteration history
