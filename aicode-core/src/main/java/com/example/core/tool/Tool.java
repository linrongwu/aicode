package com.example.core.tool;

import java.util.Map;

/**
 * 工具接口
 * 每个工具代表 Agent 可以执行的一种操作
 */
public interface Tool {

    /**
     * 工具名称（供 LLM 调用）
     */
    String getName();

    /**
     * 工具描述（告诉 LLM 这个工具能做什么）
     */
    String getDescription();

    /**
     * 参数 JSON Schema（告诉 LLM 需要传什么参数）
     */
    String getParameterSchema();

    /**
     * 执行工具
     *
     * @param params 参数 Map
     * @return 执行结果
     */
    ToolResult execute(Map<String, Object> params);
}
