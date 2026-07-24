package com.example.management.model;

import java.util.List;

/**
 * 模型管理器接口
 * 管理AI模型的配置和切换
 */
public interface ModelManager {

    /**
     * 获取所有可用模型
     *
     * @return 模型信息列表
     */
    List<ModelInfo> listModels();

    /**
     * 获取模型信息
     *
     * @param modelId 模型ID
     * @return 模型信息
     */
    ModelInfo getModelInfo(String modelId);

    /**
     * 获取当前激活的模型
     *
     * @return 模型信息
     */
    ModelInfo getCurrentModel();

    /**
     * 切换模型
     *
     * @param modelId 模型ID
     */
    void switchModel(String modelId);

    /**
     * 创建模型配置
     *
     * @param config 模型配置
     */
    void createModel(ModelConfig config);

    /**
     * 更新模型配置
     *
     * @param config 模型配置
     */
    void updateModel(ModelConfig config);

    /**
     * 删除模型
     *
     * @param modelId 模型ID
     */
    void deleteModel(String modelId);

    /**
     * 获取模型配置
     *
     * @param modelId 模型ID
     * @return 模型配置
     */
    ModelConfig getModelConfig(String modelId);
}
