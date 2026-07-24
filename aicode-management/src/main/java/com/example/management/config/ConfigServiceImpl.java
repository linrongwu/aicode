package com.example.management.config;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 配置服务实现
 * 管理应用配置的读写
 */
@Slf4j
public class ConfigServiceImpl implements ConfigService {

    private final Map<String, String> configs = new ConcurrentHashMap<>();
    private final Map<String, String> defaults = new HashMap<>();

    public ConfigServiceImpl() {
        initDefaults();
    }

    private void initDefaults() {
        // 模型配置
        defaults.put("model.default", "glm-4-flash");
        defaults.put("model.temperature", "0.7");
        defaults.put("model.maxTokens", "4096");

        // 会话配置
        defaults.put("session.autoSave", "true");
        defaults.put("session.maxHistory", "1000");

        // 记忆配置
        defaults.put("memory.shortTerm.enabled", "true");
        defaults.put("memory.longTerm.file.enabled", "true");
        defaults.put("memory.longTerm.vector.enabled", "false");
        defaults.put("memory.longTerm.vector.type", "chromadb");

        // 日志配置
        defaults.put("logging.level", "INFO");

        // 初始化默认配置
        configs.putAll(defaults);
        log.info("Initialized default configs");
    }

    @Override
    public String getConfig(String key) {
        return configs.get(key);
    }

    @Override
    public String getConfig(String key, String defaultValue) {
        return configs.getOrDefault(key, defaultValue);
    }

    @Override
    public void setConfig(String key, String value) {
        configs.put(key, value);
        log.debug("Set config: {} = {}", key, value);
    }

    @Override
    public Map<String, String> getAllConfigs() {
        return new HashMap<>(configs);
    }

    @Override
    public void resetConfig(String key) {
        String defaultValue = defaults.get(key);
        if (defaultValue != null) {
            configs.put(key, defaultValue);
            log.info("Reset config: {} to default", key);
        } else {
            configs.remove(key);
            log.info("Removed config: {}", key);
        }
    }

    @Override
    public void resetAllConfigs() {
        configs.clear();
        configs.putAll(defaults);
        log.info("Reset all configs to defaults");
    }
}
