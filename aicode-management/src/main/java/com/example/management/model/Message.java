package com.example.management.model;

import lombok.Data;
import lombok.Builder;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 消息实体
 */
@Data
@Builder
public class Message {

    /** 消息ID */
    @Builder.Default
    private String messageId = UUID.randomUUID().toString();

    /** 消息角色 */
    private Role role;

    /** 消息内容 */
    private String content;

    /** 时间戳 */
    @Builder.Default
    private Instant timestamp = Instant.now();

    /** 元数据 */
    private Map<String, Object> metadata;

    /** 向量表示（用于语义检索） */
    private List<Float> embedding;
}
