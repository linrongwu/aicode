package com.example.management.model;

import lombok.Data;
import lombok.Builder;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 会话实体
 */
@Data
@Builder
public class Session {

    /** 会话ID */
    @Builder.Default
    private String sessionId = UUID.randomUUID().toString();

    /** 会话名称 */
    private String name;

    /** 创建时间 */
    @Builder.Default
    private Instant createdAt = Instant.now();

    /** 最后修改时间 */
    @Builder.Default
    private Instant lastModified = Instant.now();

    /** 会话状态 */
    @Builder.Default
    private SessionStatus status = SessionStatus.ACTIVE;

    /** 消息历史 */
    @Builder.Default
    private List<Message> messages = new ArrayList<>();

    /** 元数据 */
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();
}
