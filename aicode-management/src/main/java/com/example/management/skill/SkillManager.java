package com.example.management.skill;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Skill管理器接口
 * 管理Skill的注册、查询和执行
 */
public interface SkillManager {

    /**
     * 注册Skill
     *
     * @param skill Skill对象
     */
    void registerSkill(Skill skill);

    /**
     * 获取Skill
     *
     * @param skillId Skill ID
     * @return Skill对象
     */
    Optional<Skill> getSkill(String skillId);

    /**
     * 获取所有Skill
     *
     * @return Skill列表
     */
    List<Skill> getAllSkills();

    /**
     * 按分类获取Skill
     *
     * @param category 分类
     * @return Skill列表
     */
    List<Skill> getSkillsByCategory(SkillCategory category);

    /**
     * 执行Skill
     *
     * @param skillId Skill ID
     * @param params  参数
     * @return 执行结果
     */
    String executeSkill(String skillId, Map<String, Object> params);

    /**
     * 启用/禁用Skill
     *
     * @param skillId Skill ID
     * @param enabled 是否启用
     */
    void toggleSkill(String skillId, boolean enabled);

    /**
     * 删除Skill
     *
     * @param skillId Skill ID
     */
    void deleteSkill(String skillId);

    /**
     * 获取所有分类
     *
     * @return 分类列表
     */
    List<SkillCategory> getAllCategories();
}
