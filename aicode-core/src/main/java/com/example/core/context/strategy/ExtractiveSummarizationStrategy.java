package com.example.core.context.strategy;

import com.example.core.llm.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * 提取式摘要策略
 *
 * 基于规则提取关键信息：用户请求、助手回答的关键句。
 * 无 API 成本，质量一般但速度快。
 * 降级：总是可用，无外部依赖。
 */
public class ExtractiveSummarizationStrategy implements SummarizationStrategy {

    @Override
    public SummaryResult summarize(List<ChatMessage> messages, int keepRecent, String model) {
        if (messages.size() <= keepRecent) return new SummaryResult(null, 0);

        int endIdx = messages.size() - keepRecent;
        List<ChatMessage> toSummarize = messages.subList(0, endIdx);

        if (toSummarize.size() < 2) return new SummaryResult(null, 0);

        List<String> keyPoints = new ArrayList<>();

        for (ChatMessage msg : toSummarize) {
            if ("system".equals(msg.role())) continue;

            String content = msg.content();
            if (content == null || content.isBlank()) continue;

            // 提取用户请求（user 消息的前 100 字符）
            if ("user".equals(msg.role()) && content.length() > 10) {
                String excerpt = content.length() > 100 ? content.substring(0, 100) + "..." : content;
                keyPoints.add("User asked: " + excerpt);
            }

            // 提取助手回答的关键句（包含代码或结论的句子）
            if ("assistant".equals(msg.role())) {
                for (String sentence : content.split("[.。]")) {
                    sentence = sentence.trim();
                    if (sentence.length() > 20 && (
                        sentence.contains("class ") || sentence.contains("public ") ||
                        sentence.contains("def ") || sentence.contains("function ") ||
                        sentence.contains("created") || sentence.contains("implemented") ||
                        sentence.contains("fixed") || sentence.contains("added")
                    )) {
                        keyPoints.add("AI: " + (sentence.length() > 150 ? sentence.substring(0, 150) + "..." : sentence));
                    }
                }
            }
        }

        if (keyPoints.isEmpty()) return new SummaryResult(null, 0);

        String summary = String.join("\n", keyPoints);
        // 截断到 500 字符
        if (summary.length() > 500) {
            summary = summary.substring(0, 500) + "...";
        }

        return new SummaryResult(summary, toSummarize.size());
    }

    @Override
    public String getName() { return "extractive"; }
}
