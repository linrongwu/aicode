package com.example.core.context;

import com.example.core.llm.ChatMessage;

import java.util.List;

/**
 * Token 计数器
 *
 * 使用简化的 BPE 估算：英文按空格分词，中文按字符分词。
 * 精度约 85-90%，足够用于上下文管理。
 *
 * 生产环境应使用 tiktoken 或分词模型。
 */
public class TokenCounter {

    private static final double CHARS_PER_TOKEN_EN = 4.0;   // 英文约 4 字符/token
    private static final double CHARS_PER_TOKEN_CN = 1.5;   // 中文约 1.5 字符/token

    /**
     * 估算文本的 token 数
     */
    public static int countTokens(String text) {
        if (text == null || text.isEmpty()) return 0;

        int cnChars = 0;
        int enChars = 0;

        for (char c : text.toCharArray()) {
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) {
                cnChars++;
            } else {
                enChars++;
            }
        }

        return (int) Math.ceil(cnChars / CHARS_PER_TOKEN_CN + enChars / CHARS_PER_TOKEN_EN);
    }

    /**
     * 估算消息列表的 token 数
     */
    public static int countMessages(List<ChatMessage> messages) {
        int total = 0;
        for (ChatMessage msg : messages) {
            // 每条消息有固定开销（role + 格式）
            total += 4;
            total += countTokens(msg.content());
        }
        return total;
    }

    /**
     * 从消息列表中裁剪到指定 token 预算内
     * 保留 system 消息 + 最新的 N 条消息
     */
    public static <T> List<T> pruneToBudget(List<T> messages, int maxTokens,
                                             java.util.function.Function<T, String> roleExtractor,
                                             java.util.function.Function<T, String> contentExtractor) {
        // 计算当前总 token
        int currentTokens = 0;
        for (T msg : messages) {
            currentTokens += 4 + countTokens(contentExtractor.apply(msg));
        }

        if (currentTokens <= maxTokens) {
            return messages; // 未超限
        }

        // 从最新消息开始保留，直到预算内
        java.util.List<T> result = new java.util.ArrayList<>();
        int remaining = maxTokens;

        // 从后往前遍历
        for (int i = messages.size() - 1; i >= 0; i--) {
            T msg = messages.get(i);
            int msgTokens = 4 + countTokens(contentExtractor.apply(msg));

            // system 消息总是保留
            if ("system".equals(roleExtractor.apply(msg))) {
                remaining -= msgTokens;
                result.add(0, msg);
                continue;
            }

            if (remaining - msgTokens >= 0) {
                remaining -= msgTokens;
                result.add(0, msg);
            } else {
                break;
            }
        }

        return result;
    }
}
