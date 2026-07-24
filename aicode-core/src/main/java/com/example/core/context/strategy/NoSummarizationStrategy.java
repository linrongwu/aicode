package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.List;

/**
 * 无摘要策略
 *
 * 直接裁剪，不生成摘要。最快但丢失信息。
 * 适用于：简单任务或延迟敏感场景。
 */
public class NoSummarizationStrategy implements SummarizationStrategy {

    @Override
    public SummaryResult summarize(List<ChatMessage> messages, int keepRecent, String model) {
        return new SummaryResult(null, 0);
    }

    @Override
    public String getName() { return "none"; }
}
