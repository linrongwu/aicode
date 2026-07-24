package com.example.management.memory;

import java.util.List;

/**
 * Embedding服务接口
 * 将文本转换为向量
 */
public interface EmbeddingService {

    /**
     * 单条文本向量化
     *
     * @param text 输入文本
     * @return 向量表示
     */
    List<Float> embed(String text);

    /**
     * 批量文本向量化
     *
     * @param texts 输入文本列表
     * @return 向量列表
     */
    List<List<Float>> embedBatch(List<String> texts);

    /**
     * 计算两个向量的余弦相似度
     *
     * @param vec1 向量1
     * @param vec2 向量2
     * @return 相似度（0-1）
     */
    float cosineSimilarity(List<Float> vec1, List<Float> vec2);

    /**
     * 获取向量维度
     *
     * @return 维度
     */
    int getDimension();
}
