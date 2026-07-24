package com.example.core.llm;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * LLM 客户端工厂
 *
 * 两层映射：
 *   模型 ID → provider → LLMClient 适配器
 *
 * 支持：
 *   - 从环境变量和本地文件加载 API Key
 *   - 运行时动态注册新 Key
 *   - 按模型 ID 自动路由到正确适配器
 */
public class LLMClientFactory {

    private final Map<String, LLMClient> clients = new ConcurrentHashMap<>();
    private final Map<String, String> modelToProvider = new ConcurrentHashMap<>();
    private final ModelRegistry modelRegistry;
    private final ApiKeyStore apiKeyStore;

    // Key 输入回调（CLI 层注入，用于提示用户输入）
    private BiConsumer<String, String> keyInputCallback = null;

    public LLMClientFactory(ModelRegistry modelRegistry, ApiKeyStore apiKeyStore) {
        this.modelRegistry = modelRegistry;
        this.apiKeyStore = apiKeyStore;
        registerFromEnvironment();
    }

    /**
     * 注册适配器并绑定模型 ID
     */
    public void register(String provider, LLMClient client, String... modelIds) {
        clients.put(provider, client);
        for (String modelId : modelIds) {
            modelToProvider.put(modelId, provider);
        }
    }

    /**
     * 根据模型 ID 获取适配器（核心路由方法）
     * 如果没有注册，自动尝试创建
     */
    public LLMClient getClientForModel(String modelId) {
        // 1. 已注册的直接返回
        String provider = modelToProvider.get(modelId);
        if (provider != null && clients.containsKey(provider)) {
            return clients.get(provider);
        }

        // 2. 尝试从 ModelRegistry 查找并自动创建
        return modelRegistry.getModel(modelId)
            .map(this::createClientForModel)
            .orElseThrow(() -> new IllegalArgumentException(
                "Unknown model: " + modelId + ". Use /models to see available models."));
    }

    /**
     * 为某个模型创建适配器
     */
    private LLMClient createClientForModel(ModelRegistry.ModelDef modelDef) {
        String provider = modelDef.provider();

        // 已有适配器直接返回
        if (clients.containsKey(provider)) {
            modelToProvider.put(modelDef.id(), provider);
            return clients.get(provider);
        }

        // 需要 API Key 的模型
        if (modelDef.envKey() != null) {
            // 优先从环境变量读
            String key = System.getenv(modelDef.envKey());

            // 其次从本地存储读
            if (key == null || key.isBlank()) {
                key = apiKeyStore.getKey(provider).orElse(null);
            }

            // 都没有，触发用户输入回调
            if (key == null || key.isBlank()) {
                if (keyInputCallback != null) {
                    keyInputCallback.accept(modelDef.envKey(), modelDef.displayName());
                    key = apiKeyStore.getKey(provider).orElse(null);
                }
            }

            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException(
                    "No API key for " + modelDef.displayName() +
                    ". Set " + modelDef.envKey() + " or use /key " + provider + " <your-key>");
            }

            // 根据 provider 类型创建适配器
            LLMClient client = createAdapter(provider, key, modelDef.baseUrl());
            register(provider, client, modelDef.id());
            return client;
        }

        // 不需要 Key 的模型（如 Ollama）
        LLMClient client = createAdapter(provider, null, modelDef.baseUrl());
        register(provider, client, modelDef.id());
        return client;
    }

    private LLMClient createAdapter(String provider, String apiKey, String baseUrl) {
        return switch (provider) {
            case "claude" -> new ClaudeAdapter(apiKey, baseUrl);
            case "ollama" -> new OllamaAdapter(baseUrl);
            default -> new OpenAIAdapter(apiKey, baseUrl); // OpenAI / DeepSeek / Moonshot / 智谱 都兼容
        };
    }

    /**
     * 从环境变量预注册
     */
    private void registerFromEnvironment() {
        for (ModelRegistry.ModelDef model : modelRegistry.getModelsNeedingKey()) {
            String envKey = model.envKey();
            if (envKey != null) {
                String key = System.getenv(envKey);
                if (key != null && !key.isBlank()) {
                    apiKeyStore.saveKey(model.provider(), key);
                }
            }
        }
    }

    /**
     * 设置 Key 输入回调（用于 CLI 交互式输入）
     */
    public void setKeyInputCallback(BiConsumer<String, String> callback) {
        this.keyInputCallback = callback;
    }

    public ModelRegistry getModelRegistry() { return modelRegistry; }
    public ApiKeyStore getApiKeyStore() { return apiKeyStore; }

    public Set<String> getRegisteredModels() { return modelToProvider.keySet(); }
    public boolean hasClients() { return !clients.isEmpty(); }
}
