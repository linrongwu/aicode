package com.example.management.skill;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Skill管理器实现
 * 管理Skill的注册、查询和执行
 */
@Slf4j
public class SkillManagerImpl implements SkillManager {

    private final Map<String, Skill> skills = new ConcurrentHashMap<>();

    public SkillManagerImpl() {
        initBuiltinSkills();
    }

    private void initBuiltinSkills() {
        // 代码生成Skill
        registerSkill(Skill.builder()
            .id("code-generation")
            .name("代码生成")
            .description("根据需求描述生成代码")
            .type(SkillType.BUILTIN)
            .category(SkillCategory.CODE_GENERATION)
            .promptTemplateId("code_generation")
            .enabled(true)
            .version("1.0")
            .author("AI Code Team")
            .build());

        // 代码审查Skill
        registerSkill(Skill.builder()
            .id("code-review")
            .name("代码审查")
            .description("审查代码质量并提供改进建议")
            .type(SkillType.BUILTIN)
            .category(SkillCategory.CODE_REVIEW)
            .promptTemplateId("code_review")
            .enabled(true)
            .version("1.0")
            .author("AI Code Team")
            .build());

        // 代码调试Skill
        registerSkill(Skill.builder()
            .id("code-debug")
            .name("代码调试")
            .description("分析代码错误并提供修复方案")
            .type(SkillType.BUILTIN)
            .category(SkillCategory.CODE_DEBUG)
            .promptTemplateId("code_debug")
            .enabled(true)
            .version("1.0")
            .author("AI Code Team")
            .build());

        log.info("Initialized {} builtin skills", skills.size());
    }

    @Override
    public void registerSkill(Skill skill) {
        skills.put(skill.getId(), skill);
        log.info("Registered skill: {} ({})", skill.getName(), skill.getId());
    }

    @Override
    public Optional<Skill> getSkill(String skillId) {
        return Optional.ofNullable(skills.get(skillId));
    }

    @Override
    public List<Skill> getAllSkills() {
        return new ArrayList<>(skills.values());
    }

    @Override
    public List<Skill> getSkillsByCategory(SkillCategory category) {
        return skills.values().stream()
            .filter(s -> s.getCategory() == category)
            .collect(Collectors.toList());
    }

    @Override
    public String executeSkill(String skillId, Map<String, Object> params) {
        Skill skill = skills.get(skillId);
        if (skill == null) {
            throw new IllegalArgumentException("Skill not found: " + skillId);
        }

        if (!skill.isEnabled()) {
            throw new IllegalStateException("Skill is disabled: " + skillId);
        }

        // 模拟执行（实际应调用核心模块）
        log.info("Executing skill: {} ({})", skill.getName(), skillId);
        return String.format("Executed skill: %s with params: %s", skill.getName(), params);
    }

    @Override
    public void toggleSkill(String skillId, boolean enabled) {
        Skill skill = skills.get(skillId);
        if (skill != null) {
            skill.setEnabled(enabled);
            log.info("Skill {} {}", enabled ? "enabled" : "disabled", skillId);
        }
    }

    @Override
    public void deleteSkill(String skillId) {
        skills.remove(skillId);
        log.info("Deleted skill: {}", skillId);
    }

    @Override
    public List<SkillCategory> getAllCategories() {
        return Arrays.asList(SkillCategory.values());
    }
}
