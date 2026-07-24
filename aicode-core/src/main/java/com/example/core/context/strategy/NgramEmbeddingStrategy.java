package com.example.core.context.strategy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * N-gram 哈希 Embedding 策略
 *
 * 基于字符级 n-gram + SHA-256 哈希生成伪向量。
 * 优点：零依赖、确定性、速度快
 * 缺点：无真实语义理解
 */
public class NgramEmbeddingStrategy implements EmbeddingStrategy {

    private static final int DIMENSION = 384;
    private static final int NGRAM_SIZE = 3;
    private final Map<String, List<Float>> cache = new ConcurrentHashMap<>();

    @Override
    public List<Float> embed(String text) {
        return cache.computeIfAbsent(text.toLowerCase().trim(), this::generate);
    }

    @Override
    public float cosineSimilarity(List<Float> vec1, List<Float> vec2) {
        if (vec1.size() != vec2.size()) throw new IllegalArgumentException("Dimension mismatch");
        float dot = 0, n1 = 0, n2 = 0;
        for (int i = 0; i < vec1.size(); i++) {
            dot += vec1.get(i) * vec2.get(i);
            n1 += vec1.get(i) * vec1.get(i);
            n2 += vec2.get(i) * vec2.get(i);
        }
        return (n1 == 0 || n2 == 0) ? 0 : dot / (float)(Math.sqrt(n1) * Math.sqrt(n2));
    }

    @Override
    public int getDimension() { return DIMENSION; }

    @Override
    public String getName() { return "ngram"; }

    private List<Float> generate(String text) {
        float[] vec = new float[DIMENSION];
        String padded = "  " + text + " ";
        for (int i = 0; i <= padded.length() - NGRAM_SIZE; i++) {
            addHash(padded.substring(i, i + NGRAM_SIZE), vec, 1.0f);
        }
        return normalize(vec);
    }

    private void addHash(String token, float[] vec, float weight) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < DIMENSION; i++) {
                vec[i] += ((hash[i % hash.length] & 0xFF) / 128.0f - 1.0f) * weight;
            }
        } catch (NoSuchAlgorithmException e) { throw new RuntimeException(e); }
    }

    private List<Float> normalize(float[] vec) {
        float norm = 0;
        for (float v : vec) norm += v * v;
        norm = (float) Math.sqrt(norm);
        List<Float> result = new ArrayList<>(DIMENSION);
        for (float v : vec) result.add(norm > 0 ? v / norm : 0);
        return result;
    }
}
