package com.example.core.loop;

import java.util.Set;
import java.util.function.Function;

/**
 * 循环策略
 * 支持注入实际的任务执行函数
 */
public class LoopStrategy {

    /**
     * 任务执行函数：输入迭代配置，输出结果字符串
     */
    private Function<IterationConfig, String> taskExecutor;

    public LoopStrategy() {}

    public LoopStrategy(Function<IterationConfig, String> taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    public void setTaskExecutor(Function<IterationConfig, String> taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    public IterationResult executeIteration(Iteration iteration, Loop loop) {
        return switch (loop.getType()) {
            case FIXED_ITERATIONS -> executeFixedIterations(iteration, loop);
            case CONDITION_BASED -> executeConditionBased(iteration, loop);
            case IMPROVEMENT_BASED -> executeImprovementBased(iteration, loop);
            case TIMEOUT_BASED -> executeTimeoutBased(iteration, loop);
            case RESOURCE_BASED -> executeResourceBased(iteration, loop);
        };
    }

    public boolean shouldContinue(Loop loop) {
        return switch (loop.getType()) {
            case FIXED_ITERATIONS -> loop.getIterationCount() <
                ((Number) loop.getConfig().getOrDefault("max_iterations", 10)).intValue();
            case CONDITION_BASED -> loop.getStatus() == Loop.LoopStatus.RUNNING;
            case IMPROVEMENT_BASED -> {
                Iteration last = loop.getLastIteration();
                yield last == null || last.getImprovement() >
                    ((Number) loop.getConfig().getOrDefault("improvement_threshold", 0.01)).doubleValue();
            }
            case TIMEOUT_BASED -> {
                long startTime = (long) loop.getConfig().getOrDefault("start_time", System.currentTimeMillis());
                long timeoutMs = ((Number) loop.getConfig().getOrDefault("timeout_ms", 60000)).longValue();
                yield (System.currentTimeMillis() - startTime) < timeoutMs;
            }
            case RESOURCE_BASED -> {
                int used = loop.getIterationCount();
                int maxTokens = ((Number) loop.getConfig().getOrDefault("max_tokens", 100000)).intValue();
                int perIteration = ((Number) loop.getConfig().getOrDefault("tokens_per_iteration", 4000)).intValue();
                yield (used * perIteration) < maxTokens;
            }
            default -> false;
        };
    }

    private IterationResult executeFixedIterations(Iteration iteration, Loop loop) {
        String output = runTask(iteration);
        return IterationResult.success(iteration.getId(), output);
    }

    private IterationResult executeConditionBased(Iteration iteration, Loop loop) {
        String output = runTask(iteration);
        return IterationResult.success(iteration.getId(), output);
    }

    private IterationResult executeImprovementBased(Iteration iteration, Loop loop) {
        String output = runTask(iteration);

        // 计算改进量：与上轮结果比较
        Iteration last = null;
        var iterations = loop.getIterations();
        if (!iterations.isEmpty()) {
            last = iterations.get(iterations.size() - 1);
        }
        if (last != null && last.getResult() != null && last.getResult().getData() != null) {
            String prevOutput = String.valueOf(last.getResult().getData());
            double improvement = computeImprovement(prevOutput, output);
            iteration.setImprovement(improvement);
        }

        return IterationResult.success(iteration.getId(), output);
    }

    private IterationResult executeTimeoutBased(Iteration iteration, Loop loop) {
        String output = runTask(iteration);
        return IterationResult.success(iteration.getId(), output);
    }

    private IterationResult executeResourceBased(Iteration iteration, Loop loop) {
        String output = runTask(iteration);
        return IterationResult.success(iteration.getId(), output);
    }

    /**
     * 执行实际任务
     */
    private String runTask(Iteration iteration) {
        if (taskExecutor != null) {
            return taskExecutor.apply(iteration.getConfig());
        }
        return "Iteration " + iteration.getId() + " completed";
    }

    /**
     * 计算改进量（0.0 ~ 1.0）
     * 基于输出长度增长和内容差异
     */
    private double computeImprovement(String prev, String current) {
        if (prev == null || current == null) return 0.0;

        // 长度变化
        double lengthRatio = current.length() > 0
            ? (double) Math.min(current.length(), prev.length()) / Math.max(current.length(), prev.length())
            : 0.0;

        // 内容差异（简单的字符级 Jaccard）
        Set<Character> prevChars = new java.util.HashSet<>();
        for (char c : prev.toCharArray()) prevChars.add(c);
        Set<Character> currChars = new java.util.HashSet<>();
        for (char c : current.toCharArray()) currChars.add(c);

        Set<Character> intersection = new java.util.HashSet<>(prevChars);
        intersection.retainAll(currChars);
        Set<Character> union = new java.util.HashSet<>(prevChars);
        union.addAll(currChars);

        double jaccard = union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();

        // 改进 = 新内容的独特性 × 长度合理性
        return (1.0 - jaccard) * 0.5 + lengthRatio * 0.5;
    }
}
