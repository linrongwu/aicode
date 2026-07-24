package com.example.core.context.strategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 暴力搜索策略
 *
 * 全量扫描所有向量，计算余弦相似度后排序。
 * 时间复杂度：O(n * d)，n=向量数，d=维度
 * 优点：实现最简单，结果最准确
 * 缺点：大数据集慢
 */
public class BruteForceSearchStrategy implements VectorSearchStrategy {

    @Override
    public List<SearchHit> search(float[] query, List<float[]> vectors, int topK) {
        List<SearchHit> hits = new ArrayList<>();

        for (int i = 0; i < vectors.size(); i++) {
            float score = cosineSimilarity(query, vectors.get(i));
            hits.add(new SearchHit(i, score));
        }

        hits.sort(Comparator.comparingDouble(SearchHit::score).reversed());
        return hits.subList(0, Math.min(topK, hits.size()));
    }

    @Override
    public String getName() { return "brute-force"; }

    private float cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) return 0;
        float dot = 0, n1 = 0, n2 = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            n1 += a[i] * a[i];
            n2 += b[i] * b[i];
        }
        return (n1 == 0 || n2 == 0) ? 0 : dot / (float)(Math.sqrt(n1) * Math.sqrt(n2));
    }
}
