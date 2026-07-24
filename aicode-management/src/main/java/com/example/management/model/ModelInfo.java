package com.example.management.model;

import lombok.Data;
import lombok.Builder;

/**
 * 模型信息（展示用）
 */
@Data
@Builder
public class ModelInfo {

    /** 模型唯一标识 */
    private String modelId;

    /** 模型名称 */
    private String modelName;

    /** 模型提供商 */
    private String provider;

    /** Token限制 */
    private Integer tokenLimit;

    /** 每1000 Token成本 */
    private Double costPer1KTokens;

    /** 是否当前激活 */
    private boolean isActive;
}
