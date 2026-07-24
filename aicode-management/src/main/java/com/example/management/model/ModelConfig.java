package com.example.management.model;

import lombok.Data;
import lombok.Builder;
import java.util.Map;

/**
 * 模型配置
 */
@Data
@Builder
public class ModelConfig {

    /** 模型唯一标识 */
    private String modelId;

    /** 模型名称 */
    private String modelName;

    /** 模型提供商 (openai, claude, etc.) */
    private String provider;

    /** API密钥 */
    private String apiKey;

    /** 模型参数 (temperature, maxTokens, etc.) */
    private Map<String, String> parameters;

    /** 是否启用 */
    private boolean enabled;
}
