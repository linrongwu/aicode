package com.example.management.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ModelManagerImpl 单元测试
 */
class ModelManagerImplTest {

    private ModelManagerImpl modelManager;

    @BeforeEach
    void setUp() {
        modelManager = new ModelManagerImpl();
    }

    @Test
    void testListModels() {
        List<ModelInfo> models = modelManager.listModels();

        assertNotNull(models);
        assertFalse(models.isEmpty());
        // 默认应该有3个模型：gpt-4, gpt-3.5-turbo, claude-3-opus
        assertTrue(models.size() >= 3);
    }

    @Test
    void testGetModelInfo() {
        ModelInfo gpt4 = modelManager.getModelInfo("gpt-4");

        assertNotNull(gpt4);
        assertEquals("gpt-4", gpt4.getModelId());
        assertEquals("GPT-4", gpt4.getModelName());
        assertEquals("openai", gpt4.getProvider());
    }

    @Test
    void testGetModelInfoNotFound() {
        ModelInfo result = modelManager.getModelInfo("nonexistent");
        assertNull(result);
    }

    @Test
    void testGetCurrentModel() {
        ModelInfo current = modelManager.getCurrentModel();

        assertNotNull(current);
        assertEquals("glm-4-flash", current.getModelId());
        assertTrue(current.isActive());
    }

    @Test
    void testSwitchModel() {
        modelManager.switchModel("gpt-3.5-turbo");

        ModelInfo current = modelManager.getCurrentModel();
        assertEquals("gpt-3.5-turbo", current.getModelId());
        assertTrue(current.isActive());

        // 验证旧模型不再激活
        ModelInfo gpt4 = modelManager.getModelInfo("gpt-4");
        assertFalse(gpt4.isActive());
    }

    @Test
    void testSwitchModelNotFound() {
        assertThrows(IllegalArgumentException.class, () -> {
            modelManager.switchModel("nonexistent");
        });
    }

    @Test
    void testCreateModel() {
        ModelConfig config = ModelConfig.builder()
            .modelId("custom-model")
            .modelName("Custom Model")
            .provider("custom")
            .enabled(true)
            .parameters(Map.of("temperature", "0.5"))
            .build();

        modelManager.createModel(config);

        ModelInfo info = modelManager.getModelInfo("custom-model");
        assertNotNull(info);
        assertEquals("Custom Model", info.getModelName());
        assertEquals("custom", info.getProvider());
    }

    @Test
    void testUpdateModel() {
        ModelConfig config = ModelConfig.builder()
            .modelId("gpt-4")
            .modelName("GPT-4 Updated")
            .provider("openai")
            .build();

        modelManager.updateModel(config);

        ModelInfo info = modelManager.getModelInfo("gpt-4");
        assertEquals("GPT-4 Updated", info.getModelName());
    }

    @Test
    void testDeleteModel() {
        modelManager.deleteModel("claude-3-opus");

        ModelInfo info = modelManager.getModelInfo("claude-3-opus");
        assertNull(info);
    }

    @Test
    void testDeleteCurrentModel() {
        modelManager.deleteModel("gpt-4");

        // 应该自动切换到其他模型
        ModelInfo current = modelManager.getCurrentModel();
        assertNotEquals("gpt-4", current.getModelId());
    }

    @Test
    void testGetModelConfig() {
        ModelConfig config = modelManager.getModelConfig("gpt-4");

        assertNotNull(config);
        assertEquals("gpt-4", config.getModelId());
        assertNotNull(config.getParameters());
    }
}
