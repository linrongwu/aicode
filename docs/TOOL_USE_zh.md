[English Version](TOOL_USE.md)

# 工具使用系统（Tool Use System）

## 概述

工具系统使 LLM 能够与文件系统交互、执行 shell 命令、搜索代码和执行 git 操作。它使用自定义的类 XML 格式进行工具调用，通过解析器从 LLM 响应中提取调用，并通过安全守卫在执行前验证操作。

## 组件

```
┌─────────────────────────────────────────────────────────────┐
│                      ToolExecutor                           │
│  registry: ToolRegistry                                     │
│  parser: ToolCallParser                                     │
│  securityGuard: SecurityGuard                               │
│                                                             │
│  executeToolCalls(llmResponse) → String                     │
│  hasToolCalls(response) → boolean                           │
│  stripToolCalls(response) → String                          │
├─────────────────────────────────────────────────────────────┤
│                     ToolRegistry                            │
│  tools: ConcurrentHashMap<String, Tool>                     │
│                                                             │
│  register(tool)                                             │
│  get(name) → Optional<Tool>                                 │
│  getAll() → List<Tool>                                      │
│  buildToolDescriptions() → String                           │
├─────────────────────────────────────────────────────────────┤
│                    ToolCallParser                            │
│  Pattern: <tool name="X" arguments={"key": "val"} />       │
│                                                             │
│  parse(response) → List<ToolCall>                           │
│  hasToolCalls(response) → boolean                           │
│  stripToolCalls(response) → String                          │
├─────────────────────────────────────────────────────────────┤
│                    SecurityGuard                            │
│  allowedBaseDir: String                                     │
│                                                             │
│  check(toolName, params) → SafetyCheck                     │
│  └─ checkShell(command)                                     │
│  └─ checkFileWrite(filePath)                                │
│  └─ checkFileRead(filePath)                                 │
│  └─ checkGit(action, args)                                  │
├─────────────────────────────────────────────────────────────┤
│                     Tool（接口）                            │
│  getName() → String                                         │
│  getDescription() → String                                  │
│  getParameterSchema() → String                              │
│  execute(params) → ToolResult                               │
└─────────────────────────────────────────────────────────────┘
```

## 6 个工具

```
┌──────────────────────────────────────────────────────────────┐
│                    已注册工具                                  │
├────────────┬─────────────────────────────────────────────────┤
│ read_file  │ 读取文件内容                                     │
│            │ 参数: {file_path: string}                        │
│            │ 返回: "File: path (N lines)\ncontent"           │
├────────────┼─────────────────────────────────────────────────┤
│ write_file │ 写入/创建文件                                    │
│            │ 参数: {file_path: string, content: string}       │
│            │ 返回: "Written N chars to path"                 │
├────────────┼─────────────────────────────────────────────────┤
│ edit_file  │ 在文件中查找并替换                               │
│            │ 参数: {file_path, old_string, new_string}        │
│            │ 返回: "Edited path (replaced N occurrences)"    │
│            │ 注意: 要求精确匹配且唯一出现                     │
├────────────┼─────────────────────────────────────────────────┤
│ shell      │ 执行 shell 命令                                 │
│            │ 参数: {command: string}                          │
│            │ 返回: stdout/stderr 输出                         │
│            │ 超时: 默认 30 秒                                 │
│            │ 操作系统感知: cmd /c（Windows）或 sh -c（Unix）  │
├────────────┼─────────────────────────────────────────────────┤
│ search_code│ 在代码文件中正则搜索                             │
│            │ 参数: {pattern: string, file_pattern: string}    │
│            │ 默认 file_pattern: "*.java"                      │
│            │ 返回: "file:line content"（最多 100 条结果）     │
├────────────┼─────────────────────────────────────────────────┤
│ git        │ Git 操作                                         │
│            │ 参数: {action: string, args: string}             │
│            │ 操作: status, diff, log, branch, add,            │
│            │       commit, checkout, push, pull               │
│            │ 超时: 30 秒                                      │
└────────────┴─────────────────────────────────────────────────┘
```

## 工具调用格式

```
包含工具调用的 LLM 响应：

"I'll create a binary search implementation.

<tool name=\"write_file\" arguments={\"file_path\": \"src/Search.java\", \"content\": \"public class Search {\\n  public static int binarySearch(int[] arr, int target) {\\n    // implementation\\n  }\\n}\"} />

<tool name=\"shell\" arguments={\"command\": \"javac src/Search.java\"} />

Now let me verify it compiles."

提取的工具调用：
  1. write_file {file_path: "src/Search.java", content: "..."}
  2. shell {command: "javac src/Search.java"}
```

## 工具执行流程

```
HarnessOrchestrator.processMessage()
    │
    ├──► LLM 返回包含 <tool> 标签的响应
    │
    ├──► toolExecutor.hasToolCalls(response)
    │       └──► ToolCallParser.hasToolCalls(response)
    │               └──► TOOL_PATTERN.matcher(response).find()
    │
    ├──► toolExecutor.executeToolCalls(response)
    │       │
    │       ├──► ToolCallParser.parse(response)
    │       │       │
    │       │       └──► 正则: <tool name="([^"]+)" arguments={([^}]*)} />
    │       │               │
    │       │               ├──► 提取 toolName
    │       │               └──► parseSimpleJson(argsJson)
    │       │                       └──► Pattern: "key": "value"
    │       │
    │       ├──► 遍历每个 ToolCall:
    │       │       │
    │       │       ├──► registry.get(toolName)
    │       │       │       └──► Optional<Tool>
    │       │       │
    │       │       ├──► securityGuard.check(toolName, arguments)
    │       │       │       │
    │       │       │       ├──► shell → checkShell(command)
    │       │       │       │       ├── 被阻止命令黑名单
    │       │       │       │       └── 危险模式正则
    │       │       │       │
    │       │       │       ├──► write_file/edit_file → checkFileWrite(path)
    │       │       │       │       ├── 路径遍历检查（..）
    │       │       │       │       └── 系统文件检查（/etc/passwd、/proc/ 等）
    │       │       │       │
    │       │       │       ├──► read_file → checkFileRead(path)
    │       │       │       │       └── 路径遍历检查（仅警告）
    │       │       │       │
    │       │       │       └──► git → checkGit(action, args)
    │       │       │               └── 阻止 git push --force
    │       │       │
    │       │       ├──► SafetyCheck.blocked → 跳过并警告
    │       │       ├──► SafetyCheck.warn → 继续但警告
    │       │       └──► SafetyCheck.ok → 继续
    │       │
    │       │       └──► tool.execute(arguments) → ToolResult
    │       │
    │       └──► results.append("[toolName] output\n")
    │
    ├──► toolExecutor.stripToolCalls(response)
    │       └──► 从响应中移除 <tool ... /> 标签
    │
    └──► 将工具结果作为用户消息反馈给 LLM
```

## 安全守卫（Security Guard）

```
┌─────────────────────────────────────────────────────────────┐
│                    SecurityGuard                             │
├─────────────────────────────────────────────────────────────┤
│ 被阻止的命令（Shell）:                                       │
│   rm -rf /, rm -rf /*, mkfs, dd if=, fork bomb,            │
│   chmod -R 777 /, wget, curl|sh, shutdown, reboot,         │
│   halt, init 0, init 6, > /dev/sda                         │
│                                                             │
│ 危险模式（正则）:                                            │
│   rm\s+-rf\s+[/~], :\(\)\s*\{, mkfs, dd\s+if=,            │
│   chmod\s+-R\s+777\s+/, /dev/sd                           │
│                                                             │
│ 路径遍历（文件操作）:                                        │
│   \.\.[\\/], \.\.                                           │
│                                                             │
│ 系统文件（写入）:                                            │
│   /etc/passwd, /etc/shadow, /etc/hosts, /proc/, /sys/      │
│                                                             │
│ Git 安全:                                                    │
│   阻止: git push --force                                   │
└─────────────────────────────────────────────────────────────┘
```

## 工具结果格式

```java
public record ToolResult(boolean success, String output, String error) {
    // 成功:
    //   ToolResult.ok("Written 245 chars to src/Main.java")
    //
    // 失败:
    //   ToolResult.fail("File not found: src/Missing.java")
    //
    // 显示:
    //   "[write_file] Written 245 chars to src/Main.java"
    //   "[shell] ERROR: Exit code 1:\ncompilation failed"
}
```

## 工具注册（Spring 配置）

```java
@Bean
public ToolRegistry toolRegistry() {
    ToolRegistry registry = new ToolRegistry();
    registry.register(new FileReadTool(BASE_DIR));      // user.dir
    registry.register(new FileWriteTool(BASE_DIR));
    registry.register(new EditTool(BASE_DIR));
    registry.register(new ShellTool(BASE_DIR));
    registry.register(new CodeSearchTool(BASE_DIR));
    registry.register(new GitTool(BASE_DIR));
    return registry;
}
```

## 已知限制

1. **自定义工具调用格式** — 使用 `<tool>` XML 标签而非标准 function-calling API
2. **基于正则的解析** — ToolCallParser 使用正则；参数中复杂嵌套 JSON 可能解析失败
3. **无参数验证** — 工具不验证参数类型，仅做 null 检查
4. **Shell 命令注入风险** — ShellTool 将命令字符串直接传递给 OS shell
5. **无文件大小限制** — read_file 将整个文件加载到内存
6. **无目录列表工具** — LLM 必须使用 shell 执行 ls/dir 命令
7. **搜索限制为 100 条结果** — CodeSearchTool 最多匹配 100 个
8. **无工具调用并行** — 即使工具之间独立，也顺序执行
9. **EditTool 要求唯一匹配** — 如果 old_string 出现多次则失败
10. **GitTool 命令有限** — 仅映射预定义的 git 操作
11. **无沙箱** — 工具对文件系统有完全访问权限（受 SecurityGuard 限制）
12. **无工具调用日志** — 无审计跟踪记录哪个工具被调用及参数
