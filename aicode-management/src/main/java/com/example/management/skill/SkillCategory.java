package com.example.management.skill;

/**
 * Skill分类枚举
 */
public enum SkillCategory {

    /** 代码生成 */
    CODE_GENERATION("代码生成"),

    /** 代码审查 */
    CODE_REVIEW("代码审查"),

    /** 代码调试 */
    CODE_DEBUG("代码调试"),

    /** 代码优化 */
    CODE_OPTIMIZE("代码优化"),

    /** 代码解释 */
    CODE_EXPLAIN("代码解释"),

    /** 测试生成 */
    TEST_GENERATION("测试生成"),

    /** 文档生成 */
    DOCUMENTATION("文档生成"),

    /** 重构 */
    REFACTORING("重构"),

    /** 翻译 */
    TRANSLATION("翻译"),

    /** 自定义 */
    CUSTOM("自定义");

    private final String label;

    SkillCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
