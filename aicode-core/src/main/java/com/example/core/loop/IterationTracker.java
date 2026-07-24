package com.example.core.loop;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 迭代跟踪器
 */
public class IterationTracker {

    private final Map<String, List<Iteration>> iterationHistory = new ConcurrentHashMap<>();

    public void trackIteration(Iteration iteration) {
        iterationHistory.computeIfAbsent(iteration.getLoopId(), k ->
            java.util.Collections.synchronizedList(new ArrayList<>()))
            .add(iteration);
    }

    public LoopStats getStats(String loopId) {
        List<Iteration> iterations = iterationHistory.getOrDefault(loopId, List.of());
        LoopStats stats = new LoopStats(loopId);
        stats.setTotalIterations(iterations.size());

        if (iterations.isEmpty()) return stats;

        long successCount = iterations.stream().filter(Iteration::isSuccess).count();
        stats.setSuccessfulIterations((int) successCount);
        stats.setFailedIterations(iterations.size() - (int) successCount);
        stats.setSuccessRate((double) successCount / iterations.size());
        return stats;
    }

    public List<Iteration> getIterations(String loopId) {
        return iterationHistory.getOrDefault(loopId, List.of());
    }
}
