[中文版本](REFLECTION_zh.md)

# Reflection Engine

## Overview

The Reflection system evaluates LLM output quality using a **strategy pattern** with automatic fallback. Three strategies are available:

1. **LLM Evaluation** (primary): Uses LLM to assess response quality — most accurate, costs 1 API call
2. **Heuristic Evaluation** (fallback): Rule-based scoring — fast, zero cost, less accurate
3. **No Evaluation** (skip): Always passes — fastest, no quality guarantee

## Architecture

```
┌─────────────────────────────────────────────┐
│        ReflectionStrategyManager            │
│  setCurrentStrategy("llm"|"heuristic"|"none")│
│  evaluate(request, response, model)          │
│                                              │
│  Fallback chain: LLM → Heuristic → None     │
└──────────┬──────────────┬──────────────┬─────┘
           │              │              │
     ┌─────▼─────┐ ┌─────▼─────┐ ┌─────▼─────┐
     │    LLM    │ │Heuristic  │ │    None   │
     │  Strategy │ │ Strategy  │ │ Strategy  │
     └───────────┘ └───────────┘ └───────────┘
```

## Components

### ReflectionStrategy (Interface)

```java
public interface ReflectionStrategy {
    record EvaluationResult(double score, boolean needsImprovement, String improvementHint) {}
    EvaluationResult evaluate(String userRequest, String response, String model);
    String getName();
}
```

### LlmReflectionStrategy

Primary strategy. Sends evaluation prompt to LLM:

```
Prompt: "Assess this AI response. Score 0.0-1.0. Is it accurate? Complete?
         Respond: SCORE: <0.0-1.0> VERDICT: <PASS/NEEDS_IMPROVEMENT> IMPROVEMENT: <hint>"
```

- Temperature: 0.1 (stable evaluation)
- Max tokens: 500
- Propagates exceptions → triggers fallback

### HeuristicReflectionStrategy

Fallback strategy. Rule-based checks:
- Response length < 50 → score -0.3
- Contains "I don't know" / "I'm not sure" → score -0.2
- Contains "error" / "Error" → score -0.1
- Threshold: score < 0.7 → needsImprovement

### NoReflectionStrategy

Always returns score=1.0, needsImprovement=false. No evaluation.

## Integration with Agent

```java
// Agent.processWithReflection()
while (loopManager.shouldContinue(loop.getId())) {
    IterationResult result = loopManager.executeIteration(loop.getId(), config);
    String response = (String) result.getData();

    // Strategy manager handles fallback automatically
    EvalResult eval = reflectionManager.evaluate(userMessage, response, model);
    if (!eval.needsImprovement()) break;

    // Build next input with improvement hint
    String nextInput = eval.improvementHint() != null
        ? eval.improvementHint()
        : "Please improve: " + userMessage;
}
```

## Known Limitations

1. **LLM evaluation cost**: Each reflection round costs 1 additional API call
2. **Heuristic is shallow**: Only checks surface-level patterns, not semantic correctness
3. **No test-driven reflection**: Cannot run tests and check results (unlike SWE-Agent)
4. **No external judge**: Cannot use a separate LLM model for evaluation
