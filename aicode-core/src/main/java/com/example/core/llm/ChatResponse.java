package com.example.core.llm;

/**
 * 统一聊天响应
 */
public record ChatResponse(
    String content,
    String model,
    int promptTokens,
    int completionTokens,
    String finishReason
) {
    public static ChatResponse of(String content) {
        return new ChatResponse(content, null, 0, 0, "stop");
    }
}
