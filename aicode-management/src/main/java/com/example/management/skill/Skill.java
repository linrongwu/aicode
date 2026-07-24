package com.example.management.skill;

import lombok.Data;
import lombok.Builder;
import java.util.Map;

/**
 * Skill实体
 */
@Data
@Builder
public class Skill {

    /** Skill唯一标识 */
    private String id;

    /** Skill名称 */
    private String name;

    /** Skill描述 */
    private String description;

    /** Skill类型 */
    private SkillType type;

    /** Skill分类 */
    private SkillCategory category;

    /** 提示词模板ID */
    private String promptTemplateId;

    /** 默认参数 */
    private Map<String, Object> defaultParams;

    /** 是否启用 */
    @Builder.Default
    private boolean enabled = true;

    /** 版本号 */
    private String version;

    /** 作者 */
    private String author;
}
