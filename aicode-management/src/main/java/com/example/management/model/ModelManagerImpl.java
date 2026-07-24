package com.example.management.model;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型管理器实现
 * 管理AI模型的配置和切换
 */
@Slf4j
public class ModelManagerImpl implements ModelManager {

    private final Map<String, ModelConfig> configs = new ConcurrentHashMap<>();
    private final Map<String, ModelInfo> models = new ConcurrentHashMap<>();
    private String currentModelId;

    public ModelManagerImpl() {
        initDefaultModels();
    }

    private void initDefaultModels() {
        // 智谱 GLM（默认）
        createModel(ModelConfig.builder()
            .modelId("glm-4-flash")
            .modelName("GLM-4 Flash")
            .provider("zhipu")
            .enabled(true)
            .parameters(Map.of("temperature", "0.7", "maxTokens", "4096"))
            .build());

        createModel(ModelConfig.builder()
            .modelId("glm-4")
            .modelName("GLM-4")
            .provider("zhipu")
            .enabled(true)
            .parameters(Map.of("temperature", "0.7", "maxTokens", "4096"))
            .build());

        // OpenAI模型
        createModel(ModelConfig.builder()
            .modelId("gpt-4")
            .modelName("GPT-4")
            .provider("openai")
            .enabled(true)
            .parameters(Map.of("temperature", "0.7", "maxTokens", "4096"))
            .build());

        createModel(ModelConfig.builder()
            .modelId("gpt-3.5-turbo")
            .modelName("GPT-3.5 Turbo")
            .provider("openai")
            .enabled(true)
            .parameters(Map.of("temperature", "0.7", "maxTokens", "4096"))
            .build());

        // Claude模型
        createModel(ModelConfig.builder()
            .modelId("claude-3-opus")
            .modelName("Claude 3 Opus")
            .provider("anthropic")
            .enabled(true)
            .parameters(Map.of("temperature", "0.7", "maxTokens", "4096"))
            .build());

        // 默认使用 GLM-4-Flash
        currentModelId = "glm-4-flash";
        ModelInfo currentModel = models.get(currentModelId);
        if (currentModel != null) {
            currentModel.setActive(true);
        }
        log.info("Initialized with default models, current: {}", currentModelId);
    }

    @Override
    public List<ModelInfo> listModels() {
        return new ArrayList<>(models.values());
    }

    @Override
    public ModelInfo getModelInfo(String modelId) {
        return models.get(modelId);
    }

    @Override
    public ModelInfo getCurrentModel() {
        return models.get(currentModelId);
    }

    @Override
    public void switchModel(String modelId) {
        if (!models.containsKey(modelId)) {
            throw new IllegalArgumentException("Model not found: " + modelId);
        }

        ModelInfo oldModel = models.get(currentModelId);
        if (oldModel != null) {
            oldModel.setActive(false);
        }

        currentModelId = modelId;
        ModelInfo newModel = models.get(modelId);
        if (newModel != null) {
            newModel.setActive(true);
        }

        log.info("Switched model to: {}", modelId);
    }

    @Override
    public void createModel(ModelConfig config) {
        configs.put(config.getModelId(), config);

        ModelInfo info = ModelInfo.builder()
            .modelId(config.getModelId())
            .modelName(config.getModelName())
            .provider(config.getProvider())
            .tokenLimit(4096)
            .costPer1KTokens(0.0)
            .isActive(config.getModelId().equals(currentModelId))
            .build();

        models.put(config.getModelId(), info);
        log.info("Created model: {} ({})", config.getModelName(), config.getModelId());
    }

    @Override
    public void updateModel(ModelConfig config) {
        configs.put(config.getModelId(), config);

        ModelInfo info = models.get(config.getModelId());
        if (info != null) {
            info.setModelName(config.getModelName());
            info.setProvider(config.getProvider());
        }

        log.info("Updated model: {}", config.getModelId());
    }

    @Override
    public void deleteModel(String modelId) {
        configs.remove(modelId);
        models.remove(modelId);

        if (modelId.equals(currentModelId) && !models.isEmpty()) {
            currentModelId = models.keySet().iterator().next();
            models.get(currentModelId).setActive(true);
        }

        log.info("Deleted model: {}", modelId);
    }

    @Override
    public ModelConfig getModelConfig(String modelId) {
        return configs.get(modelId);
    }
}
