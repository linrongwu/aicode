package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.List;

/**
 * 上下文摘要策略接口
 *
 * 支持多种摘要方式：
 * - LLM 摘要：使用 LLM 压缩旧消息（最准确，有 API 成本）
 * - 提取式摘要：提取关键句子（无 API 成本，质量一般）
 * - 无摘要：直接裁剪（最快，丢失信息）
 */
public interface SummarizationStrategy {

    record SummaryResult(String summary, int messagesConsumed) {}

    /**
     * 对消息列表进行摘要
     *
     * @param messages 完整消息列表
     * @param keepRecent 保留最近 N 条不压缩
     * @param model 使用的模型
     * @return 摘要结果
     */
    SummaryResult summarize(List<ChatMessage> messages, int keepRecent, String model);

    /**
     * 策略名称
     */
    String getName();
}
