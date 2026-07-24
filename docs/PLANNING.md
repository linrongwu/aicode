[中文版本](PLANNING_zh.md)

# Planning System

## Overview

The planning system in AI Code Agent uses the Loop infrastructure to decompose and execute tasks iteratively. Rather than a separate planning module, the Agent leverages `LoopManager` with configurable strategies to plan multi-step tasks. Each iteration represents a planning step, with the Loop's termination conditions controlling when the plan is complete.

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                       Agent                                  │
│                                                              │
│  process(sessionId, userMessage)                             │
│    └─► Simple single-pass: HarnessOrchestrator only          │
│                                                              │
│  processWithReflection(sessionId, userMessage, maxIter)      │
│    └─► Loop-based planning with quality feedback             │
│                                                              │
│  buildReflectionInput(sessionId, userMessage, loop)          │
│    └─► Determines what to feed next iteration                │
├─────────────────────────────────────────────────────────────┤
│                     LoopManager                              │
│  createLoop(name, type, config)                              │
│    └─► Creates planning "phase"                              │
│                                                              │
│  executeIteration(loopId, config)                            │
│    └─► Executes one planning step                            │
│                                                              │
│  shouldContinue(loopId)                                      │
│    └─► Decides if more planning needed                       │
├─────────────────────────────────────────────────────────────┤
│                     LoopStrategy                             │
│  taskExecutor: Function<IterationConfig, String>             │
│    └─► The actual "plan execution" function                  │
│                                                              │
│  executeIteration(iteration, loop)                           │
│    └─► Dispatches based on LoopType                          │
├─────────────────────────────────────────────────────────────┤
│                 HarnessOrchestrator                          │
│  processMessage(sessionId, userMessage)                      │
│    └─► Each planning step goes through full LLM cycle        │
└─────────────────────────────────────────────────────────────┘
```

## Planning as Loop Execution

```
Task: "Implement a REST API with CRUD operations"

Agent.processWithReflection(sessionId, task, maxIterations=5)
    │
    ▼
┌─ Iteration 1 (Planning Phase 1) ──────────────────────────┐
│  Input: "Implement a REST API with CRUD operations"         │
│                                                              │
│  HarnessOrchestrator processes via LLM:                     │
│    LLM decides to:                                          │
│    1. Create User.java entity                               │
│    2. Create UserRepository.java                            │
│    3. Create UserService.java                               │
│    4. Create UserController.java                            │
│                                                              │
│  Tools called:                                              │
│    <tool name="write_file" arguments={"file_path":          │
│      "src/main/java/com/example/User.java", ...} />        │
│    <tool name="write_file" arguments={"file_path":          │
│      "src/main/java/com/example/UserRepository.java", ...} />│
│                                                              │
│  Response: "I've created the basic REST API structure."     │
│                                                              │
│  Reflection: score=0.6 (too short, missing tests)           │
│  → needsImprovement = true                                  │
└──────────────────────────────────────────────────────────────┘
    │
    ▼
┌─ Iteration 2 (Planning Phase 2) ──────────────────────────┐
│  Input: "Previous response had issues:                      │
│          - Response too short                                │
│          - Low keyword coverage                              │
│          Please provide a better response for:              │
│          Implement a REST API with CRUD operations"         │
│                                                              │
│  LLM adds:                                                  │
│    - UserServiceTest.java                                   │
│    - Application.java (main class)                          │
│    - Error handling in Controller                           │
│                                                              │
│  Tools called:                                              │
│    <tool name="write_file" arguments={...} />               │
│    <tool name="shell" arguments={"command": "mvn compile"} />│
│                                                              │
│  Response: "I've enhanced the REST API with tests and..."   │
│                                                              │
│  Reflection: score=0.88                                     │
│  → needsImprovement = false, break loop                     │
└──────────────────────────────────────────────────────────────┘
```

## Planning Strategies

### Fixed Iterations Planning

```
LoopType: FIXED_ITERATIONS
Config: {"max_iterations": N}

Planning phases:
  Phase 1: Understand requirements → LLM analysis
  Phase 2: Design architecture → LLM design
  Phase 3: Implement core → Tool calls (write files)
  Phase 4: Add tests → Tool calls (write tests)
  Phase 5: Review and polish → LLM review + fixes
```

### Improvement-Based Planning

```
LoopType: IMPROVEMENT_BASED
Config: {"improvement_threshold": 0.05}

Planning until quality stops improving:
  Iteration 1: score = 0.5 → improvement = 0.0
  Iteration 2: score = 0.7 → improvement = 0.2 (keep going)
  Iteration 3: score = 0.85 → improvement = 0.15 (keep going)
  Iteration 4: score = 0.87 → improvement = 0.02 < threshold → stop
```

### Resource-Based Planning

```
LoopType: RESOURCE_BASED
Config: {"max_tokens": 50000, "tokens_per_iteration": 4000}

Budget tracking:
  Iteration 1: 4000 tokens used (remaining: 46000)
  Iteration 2: 8000 tokens used (remaining: 42000)
  ...
  Iteration 12: 48000 tokens used (remaining: 2000)
  Iteration 13: would exceed budget → stop
```

## Task Decomposition Flow

```
User Request
    │
    ▼
Agent.processWithReflection()
    │
    ├──► Create Loop
    │
    ├──► Iteration 1: LLM receives raw request
    │       │
    │       ├──► LLM analyzes and creates plan
    │       ├──► Tools execute plan steps
    │       └──► Returns partial result
    │
    ├──► Reflection: evaluates completeness
    │       │
    │       ├──► Missing: error handling, tests
    │       └──► Improvement hint generated
    │
    ├──► Iteration 2: LLM receives hint
    │       │
    │       ├──► LLM adds missing components
    │       ├──► Tools create additional files
    │       └──► Returns more complete result
    │
    ├──► Reflection: quality OK
    │
    └──► Return final result
```

## Loop Configuration for Planning

```java
// Planning configuration
Map<String, Object> config = Map.of(
    "max_iterations", 5,              // Max planning phases
    "improvement_threshold", 0.05,    // Stop when improvement < 5%
    "max_tokens", 100000,             // Token budget
    "tokens_per_iteration", 4000      // Estimated tokens per phase
);

// Create planning loop
Loop loop = loopManager.createLoop(
    "plan-" + sessionId,
    Loop.LoopType.FIXED_ITERATIONS,
    config
);

// Inject task executor
loop.getStrategy().setTaskExecutor(config -> {
    return harnessOrchestrator.processMessage(sessionId, planInput);
});
```

## Known Limitations

1. **No formal planning representation** - Plans are implicit in LLM responses; no structured plan object
2. **No dependency tracking** - Can't enforce "design before implementation"
3. **No rollback** - Can't undo tool actions if a planning phase fails
4. **No parallel planning phases** - All iterations are sequential
5. **No plan persistence** - Plans exist only in LLM context; lost on restart
6. **No user approval gates** - All planning phases execute automatically
7. **Reflection is the only quality gate** - No external validation
8. **Token budget is estimated** - Not tracked per-iteration from actual LLM usage
9. **No plan templates** - Each plan is generated from scratch by the LLM
10. **Limited to single session** - Planning can't span multiple sessions
