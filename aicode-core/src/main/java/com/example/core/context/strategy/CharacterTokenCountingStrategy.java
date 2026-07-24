package com.example.core.context.strategy;

/**
 * 字符级 Token 计数策略
 *
 * 英文约 4 字符/token，中文约 1.5 字符/token。
 * 零依赖，O(n)，准确率 85-90%。
 */
public class CharacterTokenCountingStrategy implements TokenCountingStrategy {

    private static final double CHARS_PER_TOKEN_EN = 4.0;
    private static final double CHARS_PER_TOKEN_CN = 1.5;

    @Override
    public int countTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        int cn = 0, en = 0;
        for (char c : text.toCharArray()) {
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) cn++;
            else en++;
        }
        return (int) Math.ceil(cn / CHARS_PER_TOKEN_CN + en / CHARS_PER_TOKEN_EN);
    }

    @Override
    public String getName() { return "character"; }
}
