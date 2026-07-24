package com.example.core.llm;

import java.util.concurrent.Flow;

/**
 * LLM 统一客户端接口
 * 所有模型提供商都实现此接口
 */
public interface LLMClient {

    /**
     * 同步调用
     */
    ChatResponse chat(ChatRequest request);

    /**
     * 流式调用（逐 token 回调）
     */
    void chatStream(ChatRequest request, Flow.Subscriber<String> tokenSubscriber);

    /**
     * 获取提供商名称
     */
    String getProviderName();
}
