package com.example.management;

import com.example.management.config.ConfigService;
import com.example.management.config.ConfigServiceImpl;
import com.example.management.memory.*;
import com.example.management.model.*;
import com.example.management.session.SessionManager;
import com.example.management.session.SessionManagerImpl;
import com.example.management.skill.SkillManager;
import com.example.management.skill.SkillManagerImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 管理模块集成测试
 */
class IntegrationTest {

    private MemoryManager memoryManager;
    private SessionManager sessionManager;
    private ModelManager modelManager;
    private SkillManager skillManager;
    private ConfigService configService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        // 初始化所有组件
        LongTermStorage fileStorage = new FileStorage(tempDir.toString());
        VectorStorage vectorStorage = new InMemoryVectorStorage(new SimpleEmbeddingService());
        memoryManager = new MemoryManagerImpl(fileStorage, vectorStorage);

        sessionManager = new SessionManagerImpl(memoryManager);
        modelManager = new ModelManagerImpl();
        skillManager = new SkillManagerImpl();
        configService = new ConfigServiceImpl();
    }

    @Test
    void testCompleteWorkflow() {
        // 1. 配置管理
        configService.setConfig("user.preference", "dark");
        assertEquals("dark", configService.getConfig("user.preference"));

        // 2. 模型管理
        ModelInfo currentModel = modelManager.getCurrentModel();
        assertNotNull(currentModel);
        assertEquals("glm-4-flash", currentModel.getModelId());

        modelManager.switchModel("gpt-3.5-turbo");
        assertEquals("gpt-3.5-turbo", modelManager.getCurrentModel().getModelId());

        // 3. 会话管理
        Session session = sessionManager.createSession("Test Project");
        assertNotNull(session);

        // 4. 添加消息
        Message userMsg = Message.builder()
            .role(Role.USER)
            .content("Write a Java hello world program")
            .build();
        sessionManager.addMessageToHistory(userMsg);

        Message aiMsg = Message.builder()
            .role(Role.ASSISTANT)
            .content("public class HelloWorld { ... }")
            .build();
        sessionManager.addMessageToHistory(aiMsg);

        // 5. 验证会话历史
        List<Message> history = sessionManager.getSessionHistory(session.getSessionId());
        assertEquals(2, history.size());

        // 6. 语义检索
        List<Message> similar = sessionManager.searchSimilar("Java", 5);
        assertNotNull(similar);

        // 7. 归档会话
        sessionManager.archiveSession(session.getSessionId());
        assertTrue(sessionManager.getAllSessions().isEmpty());

        // 8. 恢复会话
        Session restored = sessionManager.restoreSession(session.getSessionId());
        assertNotNull(restored);
        assertEquals(2, restored.getMessages().size());

        // 9. Skill执行
        String skillResult = skillManager.executeSkill("code-generation",
            Map.of("requirement", "Hello World"));
        assertNotNull(skillResult);
        assertTrue(skillResult.contains("Executed skill"));
    }

    @Test
    void testMultiSessionManagement() {
        // 创建多个会话
        Session s1 = sessionManager.createSession("Project A");
        Session s2 = sessionManager.createSession("Project B");
        Session s3 = sessionManager.createSession("Project C");

        // 在不同会话中添加消息
        sessionManager.switchSession(s1.getSessionId());
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Hello A").build());

        sessionManager.switchSession(s2.getSessionId());
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Hello B").build());

        sessionManager.switchSession(s3.getSessionId());
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Hello C").build());

        // 验证会话隔离
        assertEquals(1, sessionManager.getSessionHistory(s1.getSessionId()).size());
        assertEquals(1, sessionManager.getSessionHistory(s2.getSessionId()).size());
        assertEquals(1, sessionManager.getSessionHistory(s3.getSessionId()).size());

        // 归档部分会话
        sessionManager.archiveSession(s1.getSessionId());
        assertEquals(2, sessionManager.getAllSessions().size());

        // 清空一个会话
        sessionManager.clearHistory(s2.getSessionId());
        assertTrue(sessionManager.getSessionHistory(s2.getSessionId()).isEmpty());

        // 删除一个会话
        sessionManager.deleteSession(s3.getSessionId());
        assertEquals(1, sessionManager.getAllSessions().size());
    }

    @Test
    void testModelAndSessionIntegration() {
        // 创建会话并设置模型
        Session session = sessionManager.createSession("With Model");

        ModelInfo model = modelManager.getCurrentModel();
        session.getMetadata().put("model", model.getModelId());

        // 添加带元数据的消息
        Message msg = Message.builder()
            .role(Role.USER)
            .content("Test message")
            .metadata(Map.of("model", model.getModelId()))
            .build();
        sessionManager.addMessageToHistory(msg);

        // 验证元数据保存
        Session current = sessionManager.getCurrentSession();
        assertEquals("glm-4-flash", current.getMetadata().get("model"));

        // 切换模型后验证
        modelManager.switchModel("claude-3-opus");
        ModelInfo newModel = modelManager.getCurrentModel();
        assertEquals("claude-3-opus", newModel.getModelId());
    }

    @Test
    void testSkillAndConfigIntegration() {
        // 获取配置
        String defaultModel = configService.getConfig("model.default");
        assertEquals("glm-4-flash", defaultModel);

        // 执行Skill时使用配置
        String result = skillManager.executeSkill("code-generation",
            Map.of(
                "model", defaultModel,
                "requirement", "Test"
            ));
        assertNotNull(result);

        // 更新配置
        configService.setConfig("skill.defaultCategory", "CODE_GENERATION");
        assertEquals("CODE_GENERATION", configService.getConfig("skill.defaultCategory"));
    }

    @Test
    void testMemoryPersistence() {
        // 创建会话并添加消息
        Session session = sessionManager.createSession("Persist Test");
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Persist me").build());

        // 归档会话
        sessionManager.archiveSession(session.getSessionId());

        // 清空内存中的会话
        assertTrue(sessionManager.getAllSessions().isEmpty());

        // 从长期存储恢复
        Session restored = sessionManager.restoreSession(session.getSessionId());
        assertNotNull(restored);
        assertEquals(1, restored.getMessages().size());
        assertEquals("Persist me", restored.getMessages().get(0).getContent());
    }

    @Test
    void testVectorSearchIntegration() {
        // 创建会话并添加多条消息
        Session session = sessionManager.createSession("Search Test");

        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Java programming basics").build());
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.ASSISTANT).content("Java is a strong typed language").build());
        sessionManager.addMessageToHistory(
            Message.builder().role(Role.USER).content("Python is dynamic").build());

        // 语义检索
        List<Message> results = sessionManager.searchSimilar("Java", 5);
        assertNotNull(results);

        // 按会话检索
        List<Message> sessionResults = memoryManager.searchBySession(
            session.getSessionId(), 10);
        assertEquals(3, sessionResults.size());
    }

    @Test
    void testSkillManagement() {
        // 列出所有Skill
        List<com.example.management.skill.Skill> allSkills = skillManager.getAllSkills();
        assertTrue(allSkills.size() >= 3);

        // 按分类查询
        List<com.example.management.skill.Skill> codeGenSkills = 
            skillManager.getSkillsByCategory(com.example.management.skill.SkillCategory.CODE_GENERATION);
        assertFalse(codeGenSkills.isEmpty());

        // 获取Skill详情
        Optional<com.example.management.skill.Skill> skill = 
            skillManager.getSkill("code-generation");
        assertTrue(skill.isPresent());
        assertEquals("代码生成", skill.get().getName());

        // 启用/禁用Skill
        skillManager.toggleSkill("code-generation", false);
        skill = skillManager.getSkill("code-generation");
        assertFalse(skill.get().isEnabled());

        skillManager.toggleSkill("code-generation", true);
        skill = skillManager.getSkill("code-generation");
        assertTrue(skill.get().isEnabled());
    }

    @Test
    void testConfigurationManagement() {
        // 获取所有配置
        Map<String, String> allConfigs = configService.getAllConfigs();
        assertFalse(allConfigs.isEmpty());

        // 设置自定义配置
        configService.setConfig("custom.key", "custom.value");
        assertEquals("custom.value", configService.getConfig("custom.key"));

        // 重置单个配置
        configService.resetConfig("model.default");
        assertEquals("glm-4-flash", configService.getConfig("model.default"));

        // 重置所有配置
        configService.setConfig("temp", "value");
        configService.resetAllConfigs();
        assertNull(configService.getConfig("temp"));
        assertEquals("glm-4-flash", configService.getConfig("model.default"));
    }
}
