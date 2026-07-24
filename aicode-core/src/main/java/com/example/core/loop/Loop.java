package com.example.core.loop;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 循环
 */
public class Loop {

    public enum LoopType {
        FIXED_ITERATIONS, CONDITION_BASED, IMPROVEMENT_BASED, TIMEOUT_BASED, RESOURCE_BASED
    }

    public enum LoopStatus {
        PENDING, RUNNING, COMPLETED, FAILED, CANCELLED
    }

    private String id;
    private String name;
    private LoopType type;
    private Map<String, Object> config;
    private LoopStatus status;
    private List<Iteration> iterations;
    private LoopStrategy strategy;

    public Loop() {
        this.id = UUID.randomUUID().toString();
        this.iterations = java.util.Collections.synchronizedList(new ArrayList<>());
        this.status = LoopStatus.PENDING;
    }

    public int getIterationCount() {
        return iterations.size();
    }

    public Iteration getLastIteration() {
        return iterations.isEmpty() ? null : iterations.get(iterations.size() - 1);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LoopType getType() { return type; }
    public void setType(LoopType type) { this.type = type; }
    public Map<String, Object> getConfig() { return config; }
    public void setConfig(Map<String, Object> config) { this.config = config; }
    public LoopStatus getStatus() { return status; }
    public void setStatus(LoopStatus status) { this.status = status; }
    public List<Iteration> getIterations() { return iterations; }
    public void setIterations(List<Iteration> iterations) { this.iterations = iterations; }
    public LoopStrategy getStrategy() { return strategy; }
    public void setStrategy(LoopStrategy strategy) { this.strategy = strategy; }
}
