[English Version](REFLECTION.md)

# 反思引擎

## 概述

反思系统使用**策略模式**评估 LLM 输出质量，支持自动降级。提供三种策略：

1. **LLM 评估**（主要）：使用 LLM 评判响应质量 — 最准确，消耗 1 次 API 调用
2. **启发式评估**（降级）：基于规则的评分 — 快速、零成本、精度较低
3. **无评估**（跳过）：直接通过 — 最快、无质量保证

## 架构

```
┌─────────────────────────────────────────────┐
│        ReflectionStrategyManager            │
│  setCurrentStrategy("llm"|"heuristic"|"none")│
│  evaluate(request, response, model)          │
│                                              │
│  降级链：LLM → 启发式 → 无                   │
└──────────┬──────────────┬──────────────┬─────┘
           │              │              │
     ┌─────▼─────┐ ┌─────▼─────┐ ┌─────▼─────┐
     │    LLM    │ │ 启发式    │ │    无     │
     │  策略     │ │  策略     │ │  策略     │
     └───────────┘ └───────────┘ └───────────┘
```

## 组件

### ReflectionStrategy（接口）

```java
public interface ReflectionStrategy {
    record EvaluationResult(double score, boolean needsImprovement, String improvementHint) {}
    EvaluationResult evaluate(String userRequest, String response, String model);
    String getName();
}
```

### LlmReflectionStrategy（主要策略）

发送评估 Prompt 给 LLM：

```
Prompt: "评估这段 AI 回答。评分 0.0-1.0。是否准确？是否完整？
         回复格式：SCORE: <0.0-1.0> VERDICT: <PASS/NEEDS_IMPROVEMENT> IMPROVEMENT: <改进建议>"
```

- temperature: 0.1（保证评估稳定）
- max_tokens: 500
- 异常时向上传播 → 触发降级

### HeuristicReflectionStrategy（降级策略）

基于规则的检查：
- 响应长度 < 50 → 扣 0.3 分
- 包含 "I don't know" / "I'm not sure" → 扣 0.2 分
- 包含 "error" / "Error" → 扣 0.1 分
- 阈值：score < 0.7 → 需要改进

### NoReflectionStrategy（跳过）

直接返回 score=1.0, needsImprovement=false。不执行评估。

## 与 Agent 的集成

```java
// Agent.processWithReflection()
while (loopManager.shouldContinue(loop.getId())) {
    IterationResult result = loopManager.executeIteration(loop.getId(), config);
    String response = (String) result.getData();

    // 策略管理器自动处理降级
    EvalResult eval = reflectionManager.evaluate(userMessage, response, model);
    if (!eval.needsImprovement()) break;

    // 构建下一轮输入（带改进建议）
    String nextInput = eval.improvementHint() != null
        ? eval.improvementHint()
        : "请改进：" + userMessage;
}
```

## 已知限制

1. **LLM 评估成本**：每轮反思消耗 1 次额外 API 调用
2. **启发式较浅**：仅检查表面模式，不理解语义正确性
3. **无测试驱动反思**：无法运行测试并检查结果（不像 SWE-Agent）
4. **无外部评审**：无法使用独立的 LLM 模型进行评估
