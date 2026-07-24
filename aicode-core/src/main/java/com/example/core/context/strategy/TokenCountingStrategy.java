package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.List;

/**
 * Token 计数策略接口
 *
 * 支持多种计数方式：
 * - Character-level：字符级估算（当前实现）
 * - Code-aware：代码感知（关键字、标识符、运算符分开统计）
 * - External API：调用真实分词器（未来）
 */
public interface TokenCountingStrategy {

    /**
     * 估算文本的 token 数
     */
    int countTokens(String text);

    /**
     * 估算消息列表的 token 数
     */
    default int countMessages(List<ChatMessage> messages) {
        int total = 0;
        for (ChatMessage msg : messages) {
            total += 4; // 消息开销
            total += countTokens(msg.content());
        }
        return total;
    }

    /**
     * 策略名称
     */
    String getName();
}
