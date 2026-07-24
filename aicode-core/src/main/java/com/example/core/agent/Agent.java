package com.example.core.agent;

import com.example.core.agent.strategy.*;
import com.example.core.harness.HarnessOrchestrator;
import com.example.core.loop.LoopManager;

/**
 * Agent核心控制器
 * 协调 Harness、Planning、Reflection 引擎完成用户任务
 */
public class Agent {

    private final HarnessOrchestrator harnessOrchestrator;
    private final LoopManager loopManager;
    private final ReflectionStrategyManager reflectionManager;
    private final PlanningStrategyManager planningManager;

    public Agent(HarnessOrchestrator harnessOrchestrator, LoopManager loopManager) {
        this(harnessOrchestrator, loopManager,
            new ReflectionStrategyManager(
                new LlmReflectionStrategy(harnessOrchestrator.getLlmClientFactory())),
            new PlanningStrategyManager());
    }

    public Agent(HarnessOrchestrator harnessOrchestrator, LoopManager loopManager,
                 ReflectionStrategyManager reflectionManager,
                 PlanningStrategyManager planningManager) {
        this.harnessOrchestrator = harnessOrchestrator;
        this.loopManager = loopManager;
        this.reflectionManager = reflectionManager;
        this.planningManager = planningManager;
    }

    /**
     * 处理用户消息（单轮，无规划）
     */
    public AgentResponse process(String sessionId, String userMessage) {
        try {
            String response = harnessOrchestrator.processMessage(sessionId, userMessage);
            return AgentResponse.success(response);
        } catch (Exception e) {
            return AgentResponse.error(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /**
     * 处理用户消息（带规划循环）
     * 使用 PlanningStrategyManager 驱动规划策略（Reflexion/ReAct/Direct）
     */
    public AgentResponse processWithPlanning(String sessionId, String userMessage, int maxRounds) {
        String evalModel = harnessOrchestrator.getCurrentModel();

        PlanningStrategy.PlanResult result = planningManager.execute(
            userMessage,
            // 任务执行器：调用 Harness 生成响应
            input -> harnessOrchestrator.processMessage(sessionId, input),
            // 质量评估器：使用反思策略
            (request, response) -> {
                var eval = reflectionManager.evaluate(request, response, evalModel);
                return new PlanningStrategy.EvalResult(eval.needsImprovement(), eval.improvementHint());
            },
            maxRounds
        );

        return result.success()
            ? AgentResponse.success(result.response())
            : AgentResponse.error("Planning failed after " + result.roundsUsed() + " rounds");
    }

    /**
     * 处理用户消息（带反思循环，兼容旧接口）
     */
    public AgentResponse processWithReflection(String sessionId, String userMessage, int maxRounds) {
        return processWithPlanning(sessionId, userMessage, maxRounds);
    }

    public HarnessOrchestrator getHarnessOrchestrator() { return harnessOrchestrator; }
    public LoopManager getLoopManager() { return loopManager; }
    public ReflectionStrategyManager getReflectionManager() { return reflectionManager; }
    public PlanningStrategyManager getPlanningManager() { return planningManager; }
}
