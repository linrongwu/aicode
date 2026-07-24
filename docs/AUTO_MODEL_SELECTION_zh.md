[English Version](AUTO_MODEL_SELECTION.md)

# 自动模型选择（未来功能）

## 概述

根据任务类型、复杂度和成本优化自动选择最佳模型。在保证质量的同时实现最高性价比。

## 设计

### 任务分类

| 任务类型 | 特征 | 推荐模型档位 |
|----------|------|-------------|
| **简单问答** | 短问题、事实性回答 | 快速/便宜（GLM-4-Flash、GPT-4o-mini） |
| **代码生成** | 完整函数/类生成 | 中等（GLM-4、GPT-4o） |
| **代码审查** | 分析、建议 | 中等（GLM-4、GPT-4o） |
| **复杂调试** | 多文件分析、根因定位 | 高端（GPT-4、Claude 3.5） |
| **架构设计** | 系统设计、权衡分析 | 高端（GPT-4、Claude 3 Opus） |
| **重构** | 代码结构调整 | 中等（GLM-4、GPT-4o） |

### 成本优化矩阵

| 模型 | 质量 | 速度 | 成本（每千 tokens） | 最佳场景 |
|------|------|------|-------------------|----------|
| GLM-4-Flash | 好 | 快 | ~0.001 元 | 简单任务、大批量 |
| GLM-4 | 更好 | 中 | ~0.01 元 | 代码生成、审查 |
| GPT-4o | 更好 | 中 | ~0.005 美元 | 质量/成本平衡 |
| GPT-4 | 最佳 | 慢 | ~0.03 美元 | 复杂推理 |
| Claude 3.5 Sonnet | 最佳 | 中 | ~0.003 美元 | 长上下文、分析 |
| Claude 3 Opus | 最佳 | 慢 | ~0.015 美元 | 架构、关键任务 |

### 选择算法

```
1. 从用户输入分类任务类型
2. 检查当前模型是否能处理
3. 如果任务简单但当前模型太贵 → 建议降级
4. 如果任务复杂但当前模型太便宜 → 建议升级
5. 应用用户偏好（手动设置优先）
```

### 实现计划（第二阶段）

```java
// AutoModelSelector.java（未来）
public class AutoModelSelector {
    
    public String selectModel(String userRequest, String currentModel) {
        TaskType type = classifyTask(userRequest);
        ModelTier required = getRequiredTier(type);
        ModelTier current = getModelTier(currentModel);
        
        if (current.quality >= required.quality) {
            return currentModel; // 当前模型足够
        }
        
        return findCheapestModel(required); // 升级到满足要求的最便宜模型
    }
    
    private TaskType classifyTask(String request) {
        // 基于关键词和长度的任务分类
        if (request.length() < 50) return TaskType.SIMPLE_QA;
        if (containsCodeKeywords(request)) return TaskType.CODE_GENERATION;
        if (containsAnalysisKeywords(request)) return TaskType.COMPLEX_DEBUG;
        return TaskType.MEDIUM;
    }
}
```

### 用户控制

```bash
# 自动模式（默认）
/model auto

# 手动模式（当前行为）
/model glm-4-flash

# 设置偏好
/config model.auto_select=true
/config model.max_cost_tier=medium  # 限制最高使用中等模型
```

## 收益

1. **成本降低**：简单任务使用便宜模型，节省 60-80%
2. **质量保证**：复杂任务仍使用高端模型
3. **用户可控**：可通过手动选择覆盖自动选择
4. **透明性**：记录选择的模型和原因

## 状态：已规划（第二阶段）
