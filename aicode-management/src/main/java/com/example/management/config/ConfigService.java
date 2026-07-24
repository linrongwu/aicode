package com.example.management.config;

import java.util.Map;

/**
 * 配置服务接口
 * 管理应用配置的读写
 */
public interface ConfigService {

    /**
     * 获取配置值
     *
     * @param key 配置键
     * @return 配置值
     */
    String getConfig(String key);

    /**
     * 获取配置值（带默认值）
     *
     * @param key          配置键
     * @param defaultValue 默认值
     * @return 配置值
     */
    String getConfig(String key, String defaultValue);

    /**
     * 设置配置值
     *
     * @param key   配置键
     * @param value 配置值
     */
    void setConfig(String key, String value);

    /**
     * 获取所有配置
     *
     * @return 配置映射
     */
    Map<String, String> getAllConfigs();

    /**
     * 重置配置
     *
     * @param key 配置键
     */
    void resetConfig(String key);

    /**
     * 重置所有配置
     */
    void resetAllConfigs();
}
