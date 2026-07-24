package com.example.core.context.strategy;

import java.util.List;

/**
 * 向量搜索策略接口
 *
 * 支持多种搜索方式：
 * - Brute-force：全量扫描（最简单，O(n)）
 * - Bucket：桶索引（当前实现，O(n/64)）
 * - Sorted：排序后截断（适合小数据集）
 */
public interface VectorSearchStrategy {

    /**
     * 搜索结果
     */
    record SearchHit(int index, float score) {}

    /**
     * 在向量集中搜索最相似的 topK 个
     *
     * @param query 查询向量
     * @param vectors 所有向量
     * @param topK 返回数量
     * @return 按相似度降序排列的命中结果
     */
    List<SearchHit> search(float[] query, List<float[]> vectors, int topK);

    /**
     * 策略名称
     */
    String getName();
}
