package com.example.core.llm;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 预设模型注册表
 *
 * 定义系统支持的所有模型及其提供商信息。
 * 运行时根据用户选择的模型，自动路由到对应的 API。
 */
public class ModelRegistry {

    /**
     * 模型定义
     */
    public record ModelDef(
        String id,           // 模型 ID，如 "glm-4-flash"
        String displayName,  // 显示名称，如 "GLM-4 Flash"
        String provider,     // 提供商，如 "zhipu"
        String baseUrl,      // API Base URL
        String envKey,       // 环境变量名，如 "ZHIPU_API_KEY"
        String description   // 描述
    ) {}

    private final Map<String, ModelDef> models = new LinkedHashMap<>();

    public ModelRegistry() {
        initBuiltinModels();
    }

    private void initBuiltinModels() {
        // ===== 智谱 GLM =====
        register(new ModelDef("glm-4-flash", "GLM-4 Flash", "zhipu",
            "https://open.bigmodel.cn/api/paas/v4", "ZHIPU_API_KEY",
            "智谱GLM-4-Flash，速度快、性价比高"));
        register(new ModelDef("glm-4", "GLM-4", "zhipu",
            "https://open.bigmodel.cn/api/paas/v4", "ZHIPU_API_KEY",
            "智谱GLM-4，能力更强"));
        register(new ModelDef("glm-4-air", "GLM-4 Air", "zhipu",
            "https://open.bigmodel.cn/api/paas/v4", "ZHIPU_API_KEY",
            "智谱GLM-4-Air，轻量快速"));
        register(new ModelDef("glm-4-plus", "GLM-4 Plus", "zhipu",
            "https://open.bigmodel.cn/api/paas/v4", "ZHIPU_API_KEY",
            "智谱GLM-4-Plus，最强能力"));

        // ===== OpenAI =====
        register(new ModelDef("gpt-4", "GPT-4", "openai",
            "https://api.openai.com", "OPENAI_API_KEY",
            "OpenAI GPT-4"));
        register(new ModelDef("gpt-4o", "GPT-4o", "openai",
            "https://api.openai.com", "OPENAI_API_KEY",
            "OpenAI GPT-4o，多模态"));
        register(new ModelDef("gpt-4o-mini", "GPT-4o Mini", "openai",
            "https://api.openai.com", "OPENAI_API_KEY",
            "OpenAI GPT-4o Mini，轻量"));
        register(new ModelDef("gpt-3.5-turbo", "GPT-3.5 Turbo", "openai",
            "https://api.openai.com", "OPENAI_API_KEY",
            "OpenAI GPT-3.5 Turbo"));

        // ===== DeepSeek =====
        register(new ModelDef("deepseek-chat", "DeepSeek Chat", "deepseek",
            "https://api.deepseek.com", "DEEPSEEK_API_KEY",
            "DeepSeek 对话模型"));
        register(new ModelDef("deepseek-coder", "DeepSeek Coder", "deepseek",
            "https://api.deepseek.com", "DEEPSEEK_API_KEY",
            "DeepSeek 代码模型"));

        // ===== Claude =====
        register(new ModelDef("claude-3-5-sonnet", "Claude 3.5 Sonnet", "claude",
            "https://api.anthropic.com", "ANTHROPIC_API_KEY",
            "Anthropic Claude 3.5 Sonnet"));
        register(new ModelDef("claude-3-opus", "Claude 3 Opus", "claude",
            "https://api.anthropic.com", "ANTHROPIC_API_KEY",
            "Anthropic Claude 3 Opus，最强"));

        // ===== Moonshot =====
        register(new ModelDef("moonshot-v1-8k", "Moonshot v1 8K", "moonshot",
            "https://api.moonshot.cn", "MOONSHOT_API_KEY",
            "Moonshot/Kimi，8K上下文"));

        // ===== Ollama（本地） =====
        register(new ModelDef("llama3", "Llama 3", "ollama",
            "http://localhost:11434", null,
            "Meta Llama 3（本地运行，无需Key）"));
        register(new ModelDef("codellama", "Code Llama", "ollama",
            "http://localhost:11434", null,
            "Code Llama（本地运行，无需Key）"));
        register(new ModelDef("qwen2", "Qwen 2", "ollama",
            "http://localhost:11434", null,
            "通义千问 Qwen 2（本地运行，无需Key）"));
    }

    public void register(ModelDef model) {
        models.put(model.id(), model);
    }

    public Optional<ModelDef> getModel(String id) {
        return Optional.ofNullable(models.get(id));
    }

    public List<ModelDef> getAllModels() {
        return List.copyOf(models.values());
    }

    /**
     * 按提供商分组获取模型
     */
    public Map<String, List<ModelDef>> getModelsByProvider() {
        Map<String, List<ModelDef>> grouped = new LinkedHashMap<>();
        for (ModelDef m : models.values()) {
            grouped.computeIfAbsent(m.provider(), k -> new ArrayList<>()).add(m);
        }
        return grouped;
    }

    /**
     * 获取需要 API Key 的模型
     */
    public List<ModelDef> getModelsNeedingKey() {
        return models.values().stream()
            .filter(m -> m.envKey() != null)
            .toList();
    }
}
