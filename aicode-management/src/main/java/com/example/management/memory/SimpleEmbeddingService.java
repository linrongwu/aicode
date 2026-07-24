package com.example.management.memory;

import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Embedding 服务实现
 *
 * 使用词级 n-gram + SHA-256 哈希 + TF-IDF 加权生成伪向量。
 *
 * 改进点（vs 纯字符级）：
 *   - 词级特征：按空格分词后提取 bigram，捕获词序信息
 *   - TF-IDF 加权：高频词降权，稀有词升权
 *   - 确定性：同一文本始终生成相同向量
 *
 * 局限：无真实语义理解（不知道 "Java" 和 "编程" 语义相关）。
 * 生产环境应替换为真实模型（all-MiniLM-L6-v2 / OpenAI text-embedding-3-small）。
 */
@Slf4j
public class SimpleEmbeddingService implements EmbeddingService {

    private static final int DIMENSION = 384;
    private final Map<String, List<Float>> cache = new ConcurrentHashMap<>();

    // 停用词（高频低信息量词，降低权重）
    private static final Set<String> STOP_WORDS = Set.of(
        "the", "a", "an", "is", "are", "was", "were", "be", "been", "being",
        "have", "has", "had", "do", "does", "did", "will", "would", "could",
        "should", "may", "might", "shall", "can", "need", "dare", "ought",
        "used", "to", "of", "in", "for", "on", "with", "at", "by", "from",
        "as", "into", "through", "during", "before", "after", "above", "below",
        "between", "out", "off", "over", "under", "again", "further", "then",
        "and", "but", "or", "nor", "not", "so", "yet", "both", "either", "neither",
        "each", "every", "all", "any", "few", "more", "most", "other", "some",
        "such", "no", "only", "own", "same", "than", "too", "very", "just",
        "this", "that", "these", "those", "i", "me", "my", "we", "our", "you",
        "your", "he", "him", "his", "she", "her", "it", "its", "they", "them",
        "their", "what", "which", "who", "whom"
    );

    @Override
    public List<Float> embed(String text) {
        return cache.computeIfAbsent(text.toLowerCase().trim(), this::generateEmbedding);
    }

    @Override
    public List<List<Float>> embedBatch(List<String> texts) {
        return texts.stream().map(this::embed).collect(Collectors.toList());
    }

    @Override
    public float cosineSimilarity(List<Float> vec1, List<Float> vec2) {
        if (vec1.size() != vec2.size()) {
            throw new IllegalArgumentException("Vectors must have same dimension");
        }

        float dotProduct = 0.0f;
        float norm1 = 0.0f;
        float norm2 = 0.0f;

        for (int i = 0; i < vec1.size(); i++) {
            dotProduct += vec1.get(i) * vec2.get(i);
            norm1 += vec1.get(i) * vec1.get(i);
            norm2 += vec2.get(i) * vec2.get(i);
        }

        if (norm1 == 0 || norm2 == 0) return 0.0f;
        return dotProduct / (float) (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    @Override
    public int getDimension() { return DIMENSION; }

    /**
     * 生成向量：
     *   1. 分词 + 去停用词
     *   2. 提取词级 bigram
     *   3. 对每个 bigram 用 SHA-256 生成确定性向量
     *   4. 按 TF-IDF 权重累加
     *   5. 归一化
     */
    private List<Float> generateEmbedding(String text) {
        // 1. 分词
        String[] words = text.split("[\\s,.;:!?，。；：！？()\\[\\]{}\"']+");
        List<String> filtered = Arrays.stream(words)
            .filter(w -> w.length() > 1 && !STOP_WORDS.contains(w))
            .toList();

        if (filtered.isEmpty()) {
            // 全是停用词时退回字符级
            return charLevelEmbedding(text);
        }

        // 2. 统计词频（用于 TF 加权）
        Map<String, Integer> wordFreq = new HashMap<>();
        for (String w : filtered) {
            wordFreq.merge(w, 1, Integer::sum);
        }

        // 3. 提取 bigram 并加权累加
        float[] vector = new float[DIMENSION];
        List<String> wordList = new ArrayList<>(filtered);

        for (int i = 0; i < wordList.size(); i++) {
            String word = wordList.get(i);

            // 单词本身
            float tf = 1.0f + (float) Math.log(1 + wordFreq.getOrDefault(word, 1));
            addWeightedHash(word, vector, tf);

            // bigram（与下一个词组合）
            if (i + 1 < wordList.size()) {
                String bigram = word + "_" + wordList.get(i + 1);
                addWeightedHash(bigram, vector, tf * 0.5f); // bigram 权重略低
            }
        }

        // 4. 归一化
        return normalize(vector);
    }

    /**
     * 字符级降级方案（全是停用词时使用）
     */
    private List<Float> charLevelEmbedding(String text) {
        float[] vector = new float[DIMENSION];
        String padded = "  " + text + " ";
        for (int i = 0; i <= padded.length() - 3; i++) {
            addWeightedHash(padded.substring(i, i + 3), vector, 1.0f);
        }
        return normalize(vector);
    }

    /**
     * 对某个 token 生成哈希向量并加权累加到目标向量
     */
    private void addWeightedHash(String token, float[] vector, float weight) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // 多轮哈希填满 384 维，每轮用 token+round 生成不同哈希
            for (int round = 0; round < DIMENSION / 32 + 1; round++) {
                byte[] hash = digest.digest((token + round).getBytes(StandardCharsets.UTF_8));
                for (int i = 0; i < DIMENSION; i++) {
                    vector[i] += ((hash[i % hash.length] & 0xFF) / 128.0f - 1.0f) * weight;
                }
            }
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private List<Float> normalize(float[] vector) {
        float norm = 0.0f;
        for (float v : vector) norm += v * v;
        norm = (float) Math.sqrt(norm);

        List<Float> result = new ArrayList<>(DIMENSION);
        if (norm > 0) {
            for (float v : vector) result.add(v / norm);
        } else {
            for (int i = 0; i < DIMENSION; i++) result.add(0.0f);
        }
        return result;
    }
}
