package com.example.core.harness;

import java.util.concurrent.Flow;
import java.util.function.Consumer;

/**
 * 流式 Token 处理器
 *
 * 将 LLM 的流式输出逐 token 传递给回调，
 * 同时在后台收集完整响应用于工具调用解析。
 */
public class TokenStreamHandler implements Flow.Subscriber<String> {

    private final Consumer<String> onToken;
    private final StringBuilder fullResponse = new StringBuilder();
    private volatile boolean completed = false;
    private volatile Throwable error;

    public TokenStreamHandler(Consumer<String> onToken) {
        this.onToken = onToken;
    }

    @Override
    public void onSubscribe(Flow.Subscription subscription) {
        subscription.request(Long.MAX_VALUE);
    }

    @Override
    public void onNext(String token) {
        fullResponse.append(token);
        if (onToken != null) {
            onToken.accept(token);
        }
    }

    @Override
    public void onError(Throwable throwable) {
        this.error = throwable;
        this.completed = true;
    }

    @Override
    public void onComplete() {
        this.completed = true;
    }

    public String getFullResponse() {
        return fullResponse.toString();
    }

    public boolean isCompleted() {
        return completed;
    }

    public Throwable getError() {
        return error;
    }

    /**
     * 同步等待完成
     */
    public String awaitAndGet(long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!completed && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        if (error != null) {
            throw new RuntimeException("Stream error", error);
        }
        return fullResponse.toString();
    }
}
