[中文版本](TEST_CASES_zh.md)

# Full Test Case Reference

## Test Suite Summary

| Module | Test Class | Tests | Coverage |
|--------|-----------|-------|----------|
| config | ConfigServiceImplTest | 12 | Config CRUD, defaults, reset |
| memory | FileStorageTest | 11 | ZIP archive/restore/list/delete |
| memory | InMemoryVectorStorageTest | 13 | Save/search/delete/count |
| memory | MemoryManagerImplTest | 17 | Short-term/file/vector integration |
| model | ModelManagerImplTest | 11 | Model CRUD, switch, defaults |
| session | SessionManagerImplTest | 24 | Session CRUD, switch, archive, concurrency |
| skill | SkillManagerImplTest | 13 | Skill CRUD, execute, toggle |
| integration | IntegrationTest | 8 | Cross-module workflows |
| **Total** | | **109** | |

---

## 1. ConfigServiceImplTest (12 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testGetDefaultConfig | `getConfig("model.default")` returns "glm-4-flash" |
| 2 | testGetConfigNotFound | `getConfig("nonexistent")` returns null |
| 3 | testGetConfigWithDefault | `getConfig("nonexistent", "fallback")` returns fallback |
| 4 | testGetConfigWithDefaultExists | Existing key returns its value, not fallback |
| 5 | testSetConfig | Set a new config, verify it's stored |
| 6 | testSetConfigOverwrite | Set same key twice, verify last value wins |
| 7 | testGetAllConfigs | Returns all configs including defaults |
| 8 | testResetConfig | Reset modified key back to default value |
| 9 | testResetNonexistentConfig | Reset non-existent key doesn't throw |
| 10 | testResetAllConfigs | Reset clears custom, restores defaults |
| 11 | testDefaultConfigsExist | All expected default keys are present |
| 12 | testConfigValues | Default values match expected constants |

---

## 2. FileStorageTest (11 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testArchiveSession | Archive session to ZIP, verify listed |
| 2 | testRestoreSession | Archive → restore, verify name/messages match |
| 3 | testRestoreNonexistentSession | Restore missing session returns null |
| 4 | testListArchivedSessions | Archive 3 sessions, list returns all 3 |
| 5 | testListArchivedSessionsEmpty | Empty list when no archives exist |
| 6 | testDeleteSession | Archive → delete → not listed |
| 7 | testDeleteNonexistentSession | Delete missing session doesn't throw |
| 8 | testArchiveSessionWithMetadata | Metadata preserved through archive/restore |
| 9 | testArchiveSessionWithEmptyMessages | Empty messages list works correctly |
| 10 | testOverwriteArchive | Archive same ID twice, latest version wins |
| 11 | testMultipleArchivesAndDeletes | Archive 5, delete 2, verify 3 remain |

---

## 3. InMemoryVectorStorageTest (13 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testSave | Save message, verify count increases |
| 2 | testSaveBatch | Save 3 messages at once, count = 3 |
| 3 | testSearchSimilar | Save messages, search finds matches by cosine similarity |
| 4 | testSearchSimilarEmpty | Search on empty store returns empty list |
| 5 | testSearchBySession | Filter results by sessionId |
| 6 | testSearchBySessionEmpty | Non-existent session returns empty |
| 7 | testDeleteBySession | Delete all records for a session |
| 8 | testCount | Count reflects total saved records |
| 9 | testSaveWithExistingEmbedding | Message with pre-computed embedding is used directly |
| 10 | testSearchSimilarTopK | Results limited to topK parameter |
| 11 | testSearchSimilarRanking | Results sorted by descending similarity score |
| 12 | testConcurrentSave | Multiple threads save simultaneously without corruption |
| 13 | testSaveAutoEmbedding | Message without embedding gets auto-generated |

---

## 4. MemoryManagerImplTest (17 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testSaveAndGetShortTerm | Short-term memory save/get |
| 2 | testGetShortTermNotFound | Get non-existent key returns null |
| 3 | testSaveMultipleShortTerm | Multiple keys stored independently |
| 4 | testOverwriteShortTerm | Same key overwrite works |
| 5 | testClearShortTerm | Clear removes all entries |
| 6 | testShortTermWithObject | Store non-String objects |
| 7 | testArchiveAndRestoreSession | Archive → restore, messages preserved |
| 8 | testRestoreNonexistentSession | Restore missing returns null |
| 9 | testListArchivedSessions | List returns archived session IDs |
| 10 | testDeleteArchivedSession | Delete removes from archive |
| 11 | testArchiveSessionWithMetadata | Metadata preserved through archive |
| 12 | testSaveToVector | Single message saved to vector DB |
| 13 | testSaveBatchToVector | Batch save to vector DB |
| 14 | testSearchBySession | Search vector DB by session |
| 15 | testSearchSimilar | Semantic search returns relevant results |
| 16 | testDeleteBySession | Delete vector records by session |
| 17 | testFullWorkflow | End-to-end: save → archive → restore → verify |

---

## 5. ModelManagerImplTest (11 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testListModels | Lists default models (>= 3) |
| 2 | testGetModelInfo | Get model by ID, verify fields |
| 3 | testGetModelInfoNotFound | Non-existent model returns null |
| 4 | testGetCurrentModel | Current model is "glm-4-flash" |
| 5 | testSwitchModel | Switch to gpt-3.5-turbo, verify current |
| 6 | testSwitchModelNotFound | Switch to non-existent throws |
| 7 | testCreateModel | Create custom model, verify stored |
| 8 | testUpdateModel | Update model name, verify change |
| 9 | testDeleteModel | Delete model, verify null |
| 10 | testDeleteCurrentModel | Delete current → auto-switch to next |
| 11 | testGetModelConfig | Get config for existing model |

---

## 6. SessionManagerImplTest (24 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testCreateSession | Create session, verify name/status |
| 2 | testCreateMultipleSessions | 3 sessions, last is current |
| 3 | testSwitchSession | Switch between sessions |
| 4 | testSwitchToNonexistentSession | Switch to missing throws |
| 5 | testGetCurrentSessionAutoCreate | Auto-creates default session |
| 6 | testDeleteSession | Delete removes from list |
| 7 | testDeleteCurrentSession | Delete current → auto-switch |
| 8 | testDeleteAllSessions | Delete all → auto-creates default |
| 9 | testDeleteNonexistentSession | Delete missing doesn't throw |
| 10 | testAddMessageToHistory | Message added to current session |
| 11 | testAddMultipleMessages | Multiple messages in order |
| 12 | testGetSessionHistory | History isolated per session |
| 13 | testGetSessionHistoryNonexistent | Missing session returns empty |
| 14 | testClearHistory | Clear removes all messages |
| 15 | testClearHistoryNonexistent | Clear missing doesn't throw |
| 16 | testArchiveSession | Archive removes from active list |
| 17 | testArchiveCurrentSession | Archive current → auto-switch |
| 18 | testArchiveNonexistentSession | Archive missing throws |
| 19 | testRestoreSession | Archive → restore, status=ACTIVE |
| 20 | testRestoreNonexistentSession | Restore missing returns null |
| 21 | testSearchSimilar | Semantic search across sessions |
| 22 | testCompleteWorkflow | Full lifecycle: create → add → archive → restore → delete |
| 23 | testSessionMetadata | Metadata persists through operations |
| 24 | testConcurrentAccess | 5 threads create sessions simultaneously |

---

## 7. SkillManagerImplTest (13 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testGetAllSkills | Lists default skills (>= 3) |
| 2 | testGetSkill | Get skill by ID, verify fields |
| 3 | testGetSkillNotFound | Non-existent skill returns empty |
| 4 | testRegisterSkill | Register custom skill, verify stored |
| 5 | testGetSkillsByCategory | Filter by CODE_GENERATION category |
| 6 | testGetSkillsByCategoryEmpty | Empty list for non-existent category |
| 7 | testExecuteSkill | Execute skill, verify non-null result |
| 8 | testExecuteSkillNotFound | Execute missing skill throws |
| 9 | testExecuteDisabledSkill | Execute disabled skill throws |
| 10 | testToggleSkill | Enable/disable toggle works |
| 11 | testDeleteSkill | Register → delete → not found |
| 12 | testGetAllCategories | Returns all SkillCategory values |
| 13 | testBuiltinSkillsProperties | Built-in skills have correct version/author |

---

## 8. IntegrationTest (8 tests)

| # | Test Name | What It Tests |
|---|-----------|---------------|
| 1 | testCompleteWorkflow | Config → model → session → messages → archive → restore → skill |
| 2 | testMultiSessionManagement | 3 sessions, messages, archive, clear, delete |
| 3 | testModelAndSessionIntegration | Model + session metadata |
| 4 | testSkillAndConfigIntegration | Config + skill execution |
| 5 | testMemoryPersistence | Save → archive → clear memory → restore → verify |
| 6 | testVectorSearchIntegration | Multi-message semantic search |
| 7 | testSkillManagement | List, filter, toggle, get details |
| 8 | testConfigurationManagement | CRUD, reset, resetAll |

---

## Running Tests

```bash
# Run all tests
mvn test -pl aicode-management

# Run specific test class
mvn test -pl aicode-management -Dtest="ConfigServiceImplTest"

# Run specific test method
mvn test -pl aicode-management -Dtest="ConfigServiceImplTest#testGetDefaultConfig"

# Full build with tests
mvn clean package
```

## Test Infrastructure

- **Framework**: JUnit 5 (Jupiter)
- **Temp Directory**: `@TempDir` for file system tests
- **Concurrency**: Thread-based concurrency tests for session/vector storage
- **No mocking**: All tests use real implementations (no Mockito)
