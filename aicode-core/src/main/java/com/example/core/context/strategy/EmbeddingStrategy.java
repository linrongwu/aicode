package com.example.core.context.strategy;

import java.util.List;

/**
 * Embedding 策略接口
 *
 * 支持多种向量化方式：
 * - N-gram 哈希：基于字符 n-gram + SHA-256（当前实现）
 * - TF-IDF 加权：词级 n-gram + TF 加权
 * - 外部 API：调用真实 Embedding 服务（未来）
 */
public interface EmbeddingStrategy {

    /**
     * 将文本转换为向量
     */
    List<Float> embed(String text);

    /**
     * 批量向量化
     */
    default List<List<Float>> embedBatch(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }

    /**
     * 计算余弦相似度
     */
    float cosineSimilarity(List<Float> vec1, List<Float> vec2);

    /**
     * 向量维度
     */
    int getDimension();

    /**
     * 策略名称
     */
    String getName();
}
