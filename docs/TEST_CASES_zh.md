[English Version](TEST_CASES.md)

# 全功能测试用例参考

## 测试套件总览

| 模块 | 测试类 | 用例数 | 覆盖范围 |
|------|--------|:------:|----------|
| 配置 | ConfigServiceImplTest | 12 | 配置增删改查、默认值、重置 |
| 文件存储 | FileStorageTest | 11 | ZIP 归档/恢复/列表/删除 |
| 向量存储 | InMemoryVectorStorageTest | 13 | 保存/搜索/删除/计数 |
| 记忆管理 | MemoryManagerImplTest | 17 | 短期/文件/向量集成 |
| 模型管理 | ModelManagerImplTest | 11 | 模型增删改查、切换、默认值 |
| 会话管理 | SessionManagerImplTest | 24 | 会话增删改查、切换、归档、并发 |
| Skill管理 | SkillManagerImplTest | 13 | Skill增删改查、执行、启用/禁用 |
| 集成测试 | IntegrationTest | 8 | 跨模块工作流 |
| **合计** | | **109** | |

---

## 1. ConfigServiceImplTest（12 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testGetDefaultConfig | `getConfig("model.default")` 返回 "glm-4-flash" |
| 2 | testGetConfigNotFound | `getConfig("nonexistent")` 返回 null |
| 3 | testGetConfigWithDefault | 不存在的 key 返回 fallback 值 |
| 4 | testGetConfigWithDefaultExists | 已存在的 key 返回自身值 |
| 5 | testSetConfig | 设置新配置，验证已存储 |
| 6 | testSetConfigOverwrite | 同 key 设置两次，最后值生效 |
| 7 | testGetAllConfigs | 返回所有配置（含默认值） |
| 8 | testResetConfig | 重置修改过的 key 回默认值 |
| 9 | testResetNonexistentConfig | 重置不存在的 key 不抛异常 |
| 10 | testResetAllConfigs | 重置全部：清除自定义，恢复默认 |
| 11 | testDefaultConfigsExist | 所有预期默认 key 都存在 |
| 12 | testConfigValues | 默认值匹配预期常量 |

---

## 2. FileStorageTest（11 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testArchiveSession | 归档到 ZIP，验证已列出 |
| 2 | testRestoreSession | 归档→恢复，验证名称/消息一致 |
| 3 | testRestoreNonexistentSession | 恢复不存在的会话返回 null |
| 4 | testListArchivedSessions | 归档 3 个会话，列表返回 3 个 |
| 5 | testListArchivedSessionsEmpty | 无归档时列表为空 |
| 6 | testDeleteSession | 归档→删除→不再列出 |
| 7 | testDeleteNonexistentSession | 删除不存在的不抛异常 |
| 8 | testArchiveSessionWithMetadata | 元数据通过归档/恢复保留 |
| 9 | testArchiveSessionWithEmptyMessages | 空消息列表正常处理 |
| 10 | testOverwriteArchive | 同 ID 归档两次，最新版本生效 |
| 11 | testMultipleArchivesAndDeletes | 归档 5 个，删除 2 个，验证剩余 3 个 |

---

## 3. InMemoryVectorStorageTest（13 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testSave | 保存消息，验证计数增加 |
| 2 | testSaveBatch | 批量保存 3 条，计数 = 3 |
| 3 | testSearchSimilar | 保存后搜索能找到余弦相似的结果 |
| 4 | testSearchSimilarEmpty | 空存储搜索返回空列表 |
| 5 | testSearchBySession | 按 sessionId 过滤结果 |
| 6 | testSearchBySessionEmpty | 不存在的 session 返回空 |
| 7 | testDeleteBySession | 按 session 删除所有记录 |
| 8 | testCount | 计数反映总保存记录数 |
| 9 | testSaveWithExistingEmbedding | 预计算的 embedding 直接使用 |
| 10 | testSearchSimilarTopK | 结果限制为 topK |
| 11 | testSearchSimilarRanking | 结果按相似度降序排列 |
| 12 | testConcurrentSave | 多线程并发保存无损坏 |
| 13 | testSaveAutoEmbedding | 无 embedding 的消息自动生成 |

---

## 4. MemoryManagerImplTest（17 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testSaveAndGetShortTerm | 短期记忆存取 |
| 2 | testGetShortTermNotFound | 不存在的 key 返回 null |
| 3 | testSaveMultipleShortTerm | 多 key 独立存储 |
| 4 | testOverwriteShortTerm | 同 key 覆盖写入 |
| 5 | testClearShortTerm | 清空移除所有条目 |
| 6 | testShortTermWithObject | 存储非 String 对象 |
| 7 | testArchiveAndRestoreSession | 归档→恢复，消息保留 |
| 8 | testRestoreNonexistentSession | 恢复不存在的返回 null |
| 9 | testListArchivedSessions | 列表返回已归档的 session ID |
| 10 | testDeleteArchivedSession | 删除从归档中移除 |
| 11 | testArchiveSessionWithMetadata | 元数据通过归档保留 |
| 12 | testSaveToVector | 单条保存到向量库 |
| 13 | testSaveBatchToVector | 批量保存到向量库 |
| 14 | testSearchBySession | 按 session 搜索向量库 |
| 15 | testSearchSimilar | 语义搜索返回相关结果 |
| 16 | testDeleteBySession | 按 session 删除向量记录 |
| 17 | testFullWorkflow | 端到端：保存→归档→恢复→验证 |

---

## 5. ModelManagerImplTest（11 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testListModels | 列出默认模型（>= 3） |
| 2 | testGetModelInfo | 按 ID 获取模型，验证字段 |
| 3 | testGetModelInfoNotFound | 不存在的模型返回 null |
| 4 | testGetCurrentModel | 当前模型是 "glm-4-flash" |
| 5 | testSwitchModel | 切换到 gpt-3.5-turbo，验证当前模型 |
| 6 | testSwitchModelNotFound | 切换到不存在的模型抛异常 |
| 7 | testCreateModel | 创建自定义模型，验证已存储 |
| 8 | testUpdateModel | 更新模型名称，验证变更 |
| 9 | testDeleteModel | 删除模型，验证返回 null |
| 10 | testDeleteCurrentModel | 删除当前模型→自动切换到下一个 |
| 11 | testGetModelConfig | 获取已有模型的配置 |

---

## 6. SessionManagerImplTest（24 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testCreateSession | 创建会话，验证名称/状态 |
| 2 | testCreateMultipleSessions | 3 个会话，最后一个是当前 |
| 3 | testSwitchSession | 在会话间切换 |
| 4 | testSwitchToNonexistentSession | 切换到不存在的会话抛异常 |
| 5 | testGetCurrentSessionAutoCreate | 自动创建默认会话 |
| 6 | testDeleteSession | 删除从列表中移除 |
| 7 | testDeleteCurrentSession | 删除当前→自动切换 |
| 8 | testDeleteAllSessions | 删除全部→自动创建默认 |
| 9 | testDeleteNonexistentSession | 删除不存在的不抛异常 |
| 10 | testAddMessageToHistory | 消息添加到当前会话 |
| 11 | testAddMultipleMessages | 多条消息保持顺序 |
| 12 | testGetSessionHistory | 历史按会话隔离 |
| 13 | testGetSessionHistoryNonexistent | 不存在的会话返回空 |
| 14 | testClearHistory | 清空移除所有消息 |
| 15 | testClearHistoryNonexistent | 清空不存在的不抛异常 |
| 16 | testArchiveSession | 归档从活跃列表移除 |
| 17 | testArchiveCurrentSession | 归档当前→自动切换 |
| 18 | testArchiveNonexistentSession | 归档不存在的抛异常 |
| 19 | testRestoreSession | 归档→恢复，状态=ACTIVE |
| 20 | testRestoreNonexistentSession | 恢复不存在的返回 null |
| 21 | testSearchSimilar | 跨会话语义搜索 |
| 22 | testCompleteWorkflow | 完整生命周期：创建→添加→归档→恢复→删除 |
| 23 | testSessionMetadata | 元数据通过操作保留 |
| 24 | testConcurrentAccess | 5 个线程并发创建会话 |

---

## 7. SkillManagerImplTest（13 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testGetAllSkills | 列出默认 Skill（>= 3） |
| 2 | testGetSkill | 按 ID 获取 Skill，验证字段 |
| 3 | testGetSkillNotFound | 不存在的 Skill 返回 empty |
| 4 | testRegisterSkill | 注册自定义 Skill，验证已存储 |
| 5 | testGetSkillsByCategory | 按 CODE_GENERATION 分类过滤 |
| 6 | testGetSkillsByCategoryEmpty | 不存在的分类返回空列表 |
| 7 | testExecuteSkill | 执行 Skill，验证非空结果 |
| 8 | testExecuteSkillNotFound | 执行不存在的 Skill 抛异常 |
| 9 | testExecuteDisabledSkill | 执行已禁用的 Skill 抛异常 |
| 10 | testToggleSkill | 启用/禁用切换正常工作 |
| 11 | testDeleteSkill | 注册→删除→不存在 |
| 12 | testGetAllCategories | 返回所有 SkillCategory 值 |
| 13 | testBuiltinSkillsProperties | 内置 Skill 版本/作者正确 |

---

## 8. IntegrationTest（8 个用例）

| # | 测试名称 | 测试内容 |
|---|----------|----------|
| 1 | testCompleteWorkflow | 配置→模型→会话→消息→归档→恢复→Skill |
| 2 | testMultiSessionManagement | 3 个会话、消息、归档、清空、删除 |
| 3 | testModelAndSessionIntegration | 模型 + 会话元数据 |
| 4 | testSkillAndConfigIntegration | 配置 + Skill 执行 |
| 5 | testMemoryPersistence | 保存→归档→清空内存→恢复→验证 |
| 6 | testVectorSearchIntegration | 多消息语义搜索 |
| 7 | testSkillManagement | 列表、过滤、启用/禁用、查看详情 |
| 8 | testConfigurationManagement | CRUD、重置、全部重置 |

---

## 运行测试

```bash
# 运行全部测试
mvn test -pl aicode-management

# 运行指定测试类
mvn test -pl aicode-management -Dtest="ConfigServiceImplTest"

# 运行指定测试方法
mvn test -pl aicode-management -Dtest="ConfigServiceImplTest#testGetDefaultConfig"

# 完整构建含测试
mvn clean package
```

## 测试基础设施

- **框架**：JUnit 5（Jupiter）
- **临时目录**：`@TempDir` 用于文件系统测试
- **并发测试**：基于 Thread 的并发测试（会话/向量存储）
- **无 Mock**：所有测试使用真实实现（无 Mockito）
