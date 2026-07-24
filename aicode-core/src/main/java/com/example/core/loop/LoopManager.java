package com.example.core.loop;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * 循环管理器
 */
public class LoopManager {

    private final Map<String, Loop> loops = new ConcurrentHashMap<>();
    private final IterationTracker iterationTracker = new IterationTracker();

    public Loop createLoop(String name, Loop.LoopType type, Map<String, Object> config) {
        return createLoop(name, type, config, null);
    }

    public Loop createLoop(String name, Loop.LoopType type, Map<String, Object> config,
                           Function<IterationConfig, String> taskExecutor) {
        Loop loop = new Loop();
        loop.setName(name);
        loop.setType(type);
        loop.setConfig(config);
        loop.setStatus(Loop.LoopStatus.PENDING);

        LoopStrategy strategy = new LoopStrategy(taskExecutor);
        loop.setStrategy(strategy);

        loops.put(loop.getId(), loop);
        return loop;
    }

    public IterationResult executeIteration(String loopId, IterationConfig config) {
        Loop loop = loops.get(loopId);
        if (loop == null) throw new IllegalArgumentException("Loop not found: " + loopId);

        Iteration iteration = new Iteration();
        iteration.setLoopId(loopId);
        iteration.setConfig(config);
        iteration.setStartTime(System.currentTimeMillis());

        IterationResult result = loop.getStrategy().executeIteration(iteration, loop);

        iteration.setEndTime(System.currentTimeMillis());
        iteration.setResult(result);
        loop.getIterations().add(iteration);
        iterationTracker.trackIteration(iteration);

        return result;
    }

    public boolean shouldContinue(String loopId) {
        Loop loop = loops.get(loopId);
        if (loop == null) return false;
        return loop.getStrategy().shouldContinue(loop);
    }

    public LoopStats getStats(String loopId) {
        return iterationTracker.getStats(loopId);
    }

    public Loop getLoop(String loopId) {
        return loops.get(loopId);
    }
}
