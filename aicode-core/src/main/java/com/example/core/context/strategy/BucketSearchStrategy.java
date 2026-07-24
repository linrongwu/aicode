package com.example.core.context.strategy;

import java.util.*;

/**
 * 桶索引搜索策略
 *
 * 将向量按哈希分桶，只在同桶+相邻桶中搜索。
 * 搜索空间减少约 95%（64 桶中只比较 ~3 桶）。
 * 优点：比暴力快，实现简单
 * 缺点：桶边界可能分割相似向量
 */
public class BucketSearchStrategy implements VectorSearchStrategy {

    private static final int NUM_BUCKETS = 64;

    @Override
    public List<SearchHit> search(float[] query, List<float[]> vectors, int topK) {
        int queryBucket = computeBucket(query);

        // 收集候选：同桶 ± 1
        Set<Integer> candidateBuckets = new HashSet<>();
        for (int offset = -1; offset <= 1; offset++) {
            candidateBuckets.add((queryBucket + offset + NUM_BUCKETS) % NUM_BUCKETS);
        }

        List<SearchHit> hits = new ArrayList<>();
        for (int i = 0; i < vectors.size(); i++) {
            int bucket = computeBucket(vectors.get(i));
            if (candidateBuckets.contains(bucket)) {
                float score = cosineSimilarity(query, vectors.get(i));
                hits.add(new SearchHit(i, score));
            }
        }

        hits.sort(Comparator.comparingDouble(SearchHit::score).reversed());
        return hits.subList(0, Math.min(topK, hits.size()));
    }

    @Override
    public String getName() { return "bucket"; }

    private int computeBucket(float[] vec) {
        if (vec.length < 3) return 0;
        int hash = Float.floatToIntBits(vec[0]) * 31 + Float.floatToIntBits(vec[1]) * 31 + Float.floatToIntBits(vec[2]);
        return (hash & 0x7FFFFFFF) % NUM_BUCKETS;
    }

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
