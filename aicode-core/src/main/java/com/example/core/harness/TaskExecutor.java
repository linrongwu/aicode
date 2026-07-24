package com.example.core.harness;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 任务执行器
 */
public class TaskExecutor {

    private final ExecutorService executorService;

    public TaskExecutor() {
        this.executorService = Executors.newFixedThreadPool(4);
    }

    public CompletableFuture<String> executeAsync(java.util.function.Supplier<String> task) {
        return CompletableFuture.supplyAsync(task, executorService);
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public void shutdown() {
        executorService.shutdown();
    }
}
