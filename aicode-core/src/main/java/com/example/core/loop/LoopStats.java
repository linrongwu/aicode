package com.example.core.loop;

/**
 * 循环统计
 */
public class LoopStats {

    private String loopId;
    private int totalIterations;
    private int successfulIterations;
    private int failedIterations;
    private double successRate;

    public LoopStats(String loopId) {
        this.loopId = loopId;
    }

    public String getLoopId() { return loopId; }
    public int getTotalIterations() { return totalIterations; }
    public void setTotalIterations(int totalIterations) { this.totalIterations = totalIterations; }
    public int getSuccessfulIterations() { return successfulIterations; }
    public void setSuccessfulIterations(int successfulIterations) { this.successfulIterations = successfulIterations; }
    public int getFailedIterations() { return failedIterations; }
    public void setFailedIterations(int failedIterations) { this.failedIterations = failedIterations; }
    public double getSuccessRate() { return successRate; }
    public void setSuccessRate(double successRate) { this.successRate = successRate; }
}
