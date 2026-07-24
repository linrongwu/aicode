package com.example.management.skill;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SkillManagerImpl 单元测试
 */
class SkillManagerImplTest {

    private SkillManagerImpl skillManager;

    @BeforeEach
    void setUp() {
        skillManager = new SkillManagerImpl();
    }

    @Test
    void testGetAllSkills() {
        List<Skill> skills = skillManager.getAllSkills();

        assertNotNull(skills);
        assertFalse(skills.isEmpty());
        // 默认应该有3个内置Skill
        assertTrue(skills.size() >= 3);
    }

    @Test
    void testGetSkill() {
        Optional<Skill> skill = skillManager.getSkill("code-generation");

        assertTrue(skill.isPresent());
        assertEquals("代码生成", skill.get().getName());
        assertEquals(SkillType.BUILTIN, skill.get().getType());
        assertEquals(SkillCategory.CODE_GENERATION, skill.get().getCategory());
    }

    @Test
    void testGetSkillNotFound() {
        Optional<Skill> skill = skillManager.getSkill("nonexistent");
        assertFalse(skill.isPresent());
    }

    @Test
    void testRegisterSkill() {
        Skill customSkill = Skill.builder()
            .id("custom-skill")
            .name("Custom Skill")
            .description("A custom skill")
            .type(SkillType.CUSTOM)
            .category(SkillCategory.CUSTOM)
            .enabled(true)
            .build();

        skillManager.registerSkill(customSkill);

        Optional<Skill> retrieved = skillManager.getSkill("custom-skill");
        assertTrue(retrieved.isPresent());
        assertEquals("Custom Skill", retrieved.get().getName());
    }

    @Test
    void testGetSkillsByCategory() {
        List<Skill> codeGenSkills = skillManager.getSkillsByCategory(SkillCategory.CODE_GENERATION);

        assertNotNull(codeGenSkills);
        assertFalse(codeGenSkills.isEmpty());
        assertTrue(codeGenSkills.stream()
            .allMatch(s -> s.getCategory() == SkillCategory.CODE_GENERATION));
    }

    @Test
    void testGetSkillsByCategoryEmpty() {
        List<Skill> skills = skillManager.getSkillsByCategory(SkillCategory.TRANSLATION);
        // 默认没有翻译相关的Skill
        assertTrue(skills.isEmpty());
    }

    @Test
    void testExecuteSkill() {
        String result = skillManager.executeSkill("code-generation",
            Map.of("requirement", "Sort array"));

        assertNotNull(result);
        assertTrue(result.contains("Executed skill"));
    }

    @Test
    void testExecuteSkillNotFound() {
        assertThrows(IllegalArgumentException.class, () -> {
            skillManager.executeSkill("nonexistent", Map.of());
        });
    }

    @Test
    void testExecuteDisabledSkill() {
        skillManager.toggleSkill("code-generation", false);

        assertThrows(IllegalStateException.class, () -> {
            skillManager.executeSkill("code-generation", Map.of());
        });
    }

    @Test
    void testToggleSkill() {
        skillManager.toggleSkill("code-generation", false);

        Optional<Skill> skill = skillManager.getSkill("code-generation");
        assertTrue(skill.isPresent());
        assertFalse(skill.get().isEnabled());

        skillManager.toggleSkill("code-generation", true);

        skill = skillManager.getSkill("code-generation");
        assertTrue(skill.get().isEnabled());
    }

    @Test
    void testDeleteSkill() {
        Skill skill = Skill.builder()
            .id("to-delete")
            .name("To Delete")
            .type(SkillType.CUSTOM)
            .category(SkillCategory.CUSTOM)
            .build();

        skillManager.registerSkill(skill);
        assertTrue(skillManager.getSkill("to-delete").isPresent());

        skillManager.deleteSkill("to-delete");
        assertFalse(skillManager.getSkill("to-delete").isPresent());
    }

    @Test
    void testGetAllCategories() {
        List<SkillCategory> categories = skillManager.getAllCategories();

        assertNotNull(categories);
        assertFalse(categories.isEmpty());
        assertEquals(SkillCategory.values().length, categories.size());
    }

    @Test
    void testBuiltinSkillsProperties() {
        // 验证内置Skill的属性
        Skill codeGen = skillManager.getSkill("code-generation").orElseThrow();
        assertEquals("1.0", codeGen.getVersion());
        assertEquals("AI Code Team", codeGen.getAuthor());
        assertNotNull(codeGen.getPromptTemplateId());

        Skill codeReview = skillManager.getSkill("code-review").orElseThrow();
        assertEquals("1.0", codeReview.getVersion());

        Skill codeDebug = skillManager.getSkill("code-debug").orElseThrow();
        assertEquals("1.0", codeDebug.getVersion());
    }
}
