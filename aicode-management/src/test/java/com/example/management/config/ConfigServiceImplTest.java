package com.example.management.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ConfigServiceImpl 单元测试
 */
class ConfigServiceImplTest {

    private ConfigServiceImpl configService;

    @BeforeEach
    void setUp() {
        configService = new ConfigServiceImpl();
    }

    @Test
    void testGetDefaultConfig() {
        String value = configService.getConfig("model.default");

        assertNotNull(value);
        assertEquals("glm-4-flash", value);
    }

    @Test
    void testGetConfigNotFound() {
        String value = configService.getConfig("nonexistent");

        assertNull(value);
    }

    @Test
    void testGetConfigWithDefault() {
        String value = configService.getConfig("nonexistent", "default-value");

        assertEquals("default-value", value);
    }

    @Test
    void testGetConfigWithDefaultExists() {
        String value = configService.getConfig("model.default", "fallback");

        assertEquals("glm-4-flash", value);
    }

    @Test
    void testSetConfig() {
        configService.setConfig("custom.key", "custom.value");

        String value = configService.getConfig("custom.key");
        assertEquals("custom.value", value);
    }

    @Test
    void testSetConfigOverwrite() {
        configService.setConfig("key", "value1");
        configService.setConfig("key", "value2");

        assertEquals("value2", configService.getConfig("key"));
    }

    @Test
    void testGetAllConfigs() {
        Map<String, String> configs = configService.getAllConfigs();

        assertNotNull(configs);
        assertFalse(configs.isEmpty());
        // 应该包含默认配置
        assertTrue(configs.containsKey("model.default"));
        assertTrue(configs.containsKey("session.autoSave"));
    }

    @Test
    void testResetConfig() {
        configService.setConfig("model.default", "custom-model");

        configService.resetConfig("model.default");

        assertEquals("glm-4-flash", configService.getConfig("model.default"));
    }

    @Test
    void testResetNonexistentConfig() {
        // 重置不存在的配置不应抛出异常
        assertDoesNotThrow(() -> configService.resetConfig("nonexistent"));
    }

    @Test
    void testResetAllConfigs() {
        configService.setConfig("custom1", "value1");
        configService.setConfig("custom2", "value2");

        configService.resetAllConfigs();

        // 自定义配置应该被清除
        assertNull(configService.getConfig("custom1"));
        assertNull(configService.getConfig("custom2"));

        // 默认配置应该恢复
        assertEquals("glm-4-flash", configService.getConfig("model.default"));
    }

    @Test
    void testDefaultConfigsExist() {
        // 验证所有默认配置都存在
        assertNotNull(configService.getConfig("model.default"));
        assertNotNull(configService.getConfig("model.temperature"));
        assertNotNull(configService.getConfig("model.maxTokens"));
        assertNotNull(configService.getConfig("session.autoSave"));
        assertNotNull(configService.getConfig("session.maxHistory"));
        assertNotNull(configService.getConfig("memory.shortTerm.enabled"));
        assertNotNull(configService.getConfig("memory.longTerm.file.enabled"));
        assertNotNull(configService.getConfig("logging.level"));
    }

    @Test
    void testConfigValues() {
        assertEquals("glm-4-flash", configService.getConfig("model.default"));
        assertEquals("0.7", configService.getConfig("model.temperature"));
        assertEquals("4096", configService.getConfig("model.maxTokens"));
        assertEquals("true", configService.getConfig("session.autoSave"));
        assertEquals("1000", configService.getConfig("session.maxHistory"));
        assertEquals("true", configService.getConfig("memory.shortTerm.enabled"));
        assertEquals("true", configService.getConfig("memory.longTerm.file.enabled"));
        assertEquals("INFO", configService.getConfig("logging.level"));
    }
}
