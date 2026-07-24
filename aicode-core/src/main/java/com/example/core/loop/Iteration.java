package com.example.core.loop;

import java.util.UUID;

/**
 * 迭代
 */
public class Iteration {

    private String id;
    private String loopId;
    private IterationConfig config;
    private IterationResult result;
    private long startTime;
    private long endTime;
    private double improvement;

    public Iteration() {
        this.id = UUID.randomUUID().toString();
    }

    public boolean isSuccess() {
        return result != null && result.isSuccess();
    }

    public long getDuration() {
        return endTime - startTime;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLoopId() { return loopId; }
    public void setLoopId(String loopId) { this.loopId = loopId; }
    public IterationConfig getConfig() { return config; }
    public void setConfig(IterationConfig config) { this.config = config; }
    public IterationResult getResult() { return result; }
    public void setResult(IterationResult result) { this.result = result; }
    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }
    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }
    public double getImprovement() { return improvement; }
    public void setImprovement(double improvement) { this.improvement = improvement; }
}
