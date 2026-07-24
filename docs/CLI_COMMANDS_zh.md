[English Version](CLI_COMMANDS.md)

# CLI 命令

## 概述

AI Code Agent 提供了 CLI 界面，使用斜杠命令进行会话管理、模型切换、API Key 配置和技能管理。CLI 使用读取-评估-打印循环（REPL），支持流式输出和 ANSI 颜色格式化。

## 架构

```
┌─────────────────────────────────────────────────────────────┐
│                 AiCodeCliApplication                         │
│  main() → Spring Context → CommandProcessor                  │
│                                                             │
│  REPL 循环:                                                  │
│    while (running) {                                        │
│      print("aicode> ")                                      │
│      input = scanner.nextLine()                             │
│      command = inputParser.parseInput(input)                │
│      if MESSAGE: processCommandStreaming(input, onToken)    │
│      else: processCommand(input)                            │
│    }                                                        │
├─────────────────────────────────────────────────────────────┤
│                    UserInputParser                           │
│  parseInput(input) → ParsedCommand                          │
│                                                             │
│  以 "/" 开头 → parseCommand()                               │
│  否则 → ParsedCommand(MESSAGE, {content: input})           │
├─────────────────────────────────────────────────────────────┤
│                   CommandProcessor                          │
│  processCommand(input) → String                             │
│  processCommandStreaming(input, onToken) → String           │
│                                                             │
│  switch (command.getType()) {                               │
│    HELP → handleHelp()                                      │
│    MODELS → handleModels()                                  │
│    MODEL → handleModel(command)                             │
│    NEW → handleNew(command)                                 │
│    SWITCH → handleSwitch(command)                           │
│    DELETE → handleDelete(command)                           │
│    LIST → handleList()                                      │
│    KEY → handleKey(command)                                 │
│    SKILL → handleSkill(command)                             │
│    STATUS → handleStatus()                                  │
│    CLEAR → handleClear()                                    │
│    EXIT → handleExit()                                      │
│    MESSAGE → handleMessage(command)                         │
│  }                                                          │
├─────────────────────────────────────────────────────────────┤
│                   OutputFormatter                            │
│  formatHelp()                                               │
│  formatStatus(session, model)                               │
│  formatSessionList(sessions, current)                       │
│  formatModelList(models, current)                           │
│  formatSuccess(message) → "✓ message"                       │
│  formatError(message) → "✗ Error: message"                  │
│  formatAIResponse(response) → 带边框文本                    │
└─────────────────────────────────────────────────────────────┘
```

## 命令类型

```java
public enum CommandType {
    NONE,      // 空输入
    HELP,      // /help
    CLEAR,     // /clear
    LIST,      // /list
    NEW,       // /new <name>
    SWITCH,    // /switch <session>
    DELETE,    // /delete <session>
    MODELS,    // /models
    MODEL,     // /model <model-id>
    SKILL,     // /skill <action> [args]
    KEY,       // /key <action> [args]
    STATUS,    // /status
    EXIT,      // /exit 或 /quit
    MESSAGE,   // 任何非命令文本
    UNKNOWN    // 未识别的命令
}
```

## 所有命令

### /help - 显示帮助

```
aicode> /help

可用命令：
────────────────────────────────────────
/help                  显示帮助信息
/clear                 清屏
/status                显示当前状态
/exit                  退出程序

会话管理：
/list                  列出所有会话
/new <name>            创建新会话
/switch <id>           切换会话

模型管理：
/models                列出可用模型
/model <id>            切换模型

API Key 管理：
/key list              查看 key 配置状态
/key set <provider> <key>  配置 API Key
/key remove <provider>  移除 API Key

技能管理：
/skill list            列出所有技能
/skill info <id>       查看技能详情
/skill run <id>        执行技能
────────────────────────────────────────
输入纯文本与 AI 聊天
```

### /models - 列出可用模型

```
aicode> /models

可用模型：
─────────────────────────────────────
   glm-4-flash
   glm-4
 * gpt-4
   gpt-3.5-turbo
   claude-3-opus
─────────────────────────────────────

（* = 当前活跃模型）
```

### /model - 切换模型

```
aicode> /model gpt-4
✓ 已切换到模型: gpt-4

aicode> /model nonexistent
✗ Error: Model not found: nonexistent
```

实现：
```java
private String handleModel(ParsedCommand command) {
    String target = command.getTarget();
    modelManager.switchModel(target);
    harnessOrchestrator.setCurrentModel(target);  // 与核心同步
    return outputFormatter.formatSuccess("Switched to model: " + target);
}
```

### /new - 创建会话

```
aicode> /new project-alpha
✓ 已创建并切换到会话: project-alpha

aicode> /new
✗ Error: Usage: /new <session-name>
```

### /switch - 切换会话

```
aicode> /list

会话：
─────────────────────────────────────
  project-alpha
 * default
  bug-fixes
─────────────────────────────────────

aicode> /switch project-alpha
✓ 已切换到会话: project-alpha
```

### /delete - 删除会话

```
aicode> /delete bug-fixes
✓ 已删除会话: bug-fixes
```

### /list - 列出会话

```
aicode> /list

会话：
─────────────────────────────────────
 * project-alpha
   default
─────────────────────────────────────

（* = 当前会话）
```

### /key - API Key 管理

```
aicode> /key list

API Key 状态：
──────────────────────────────────────
  zhipu        ✓ 已配置
  openai       ✗ 未配置
  deepseek     ✗ 未配置
  claude       ✗ 未配置
  moonshot     ✗ 未配置
  ollama       N/A（本地）
──────────────────────────────────────
使用 /key set <provider> <key> 进行配置。

aicode> /key set openai sk-xxxxxxxxxxxx
✓ API Key 已保存（本地存储于 ~/.aicode/keys.json）

aicode> /key remove openai
✓ 已移除 openai 的 API Key
```

### /skill - 技能管理

```
aicode> /skill list

可用技能：
──────────────────────────────────────
  code-generation     代码生成
  code-review         代码审查
  code-debug          代码调试
──────────────────────────────────────

aicode> /skill info code-generation

技能: code-generation
名称: 代码生成
描述: 根据需求生成代码
分类: CODE
类型: GENERATION
启用: 是

aicode> /skill run code-generation
✓ 技能执行成功
```

### /status - 显示当前状态

```
aicode> /status

┌─────────────────────────────────────┐
│           当前状态                   │
├─────────────────────────────────────┤
│  会话: project-alpha                │
│  模型: glm-4-flash                  │
└─────────────────────────────────────┘
```

### /clear - 清屏

```
aicode> /clear
[ANSI 转义: \033[2J\033[H]
```

### /exit - 退出程序

```
aicode> /exit

再见！感谢使用 AI Code Agent。
```

实现：
```java
private String handleExit() {
    Session currentSession = sessionManager.getCurrentSession();
    if (currentSession != null && !currentSession.getMessages().isEmpty()) {
        sessionManager.archiveSession(currentSession.getSessionId());
    }
    return "Goodbye! Thank you for using AI Code Agent.";
}
```

## 消息处理（流式）

```
aicode> Write a hello world in Java

[青色输出 - 逐 token 流式显示]
──────────────────────────────────────────────────────────
Here's a simple Hello World program in Java:

public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, World!");
    }
}
──────────────────────────────────────────────────────────
```

流式实现：
```java
if (command.getType() == CommandType.MESSAGE) {
    System.out.print("\033[36m");  // 青色
    String result = commandProcessor.processCommandStreaming(input, token -> {
        System.out.print(token);
        System.out.flush();
    });
    System.out.println("\033[0m");  // 重置颜色
}
```

## 输入解析规则

```
UserInputParser.parseInput(input)
    │
    ├──► null 或空 → ParsedCommand(NONE)
    │
    ├──► 以 "/" 开头 → parseCommand()
    │       │
    │       ├── 按空白分割（最多 2 部分）
    │       ├── commandStr = 第一部分（小写）
    │       ├── argsStr = 剩余部分
    │       │
    │       ├── 目标命令（/switch、/delete、/model、/new）:
    │       │   args = {"target": argsStr}
    │       │
    │       └── 其他命令（/skill、/key）:
    │           args = {"content": argsStr}
    │           （也支持 --key value 格式）
    │
    └──► 否则 → ParsedCommand(MESSAGE, {"content": input})
```

## 已知限制

1. **无 Tab 补全** — 命令和文件路径无自动补全
2. **无命令历史** — 之前的命令不保存
3. **无多行输入** — 每行是独立命令
4. **工具结果无流式输出** — 工具输出在完整响应后显示
5. **ANSI 颜色硬编码** — 无颜色主题配置
6. **无输入验证** — 命令不一致地验证参数格式
7. **无 /undo 命令** — 无法撤销上一个操作
8. **无 /history 命令** — 无法查看对话历史
9. **无 /export 命令** — 无法将对话导出为文件
10. **退出时自动归档** — /exit 时当前会话自动归档；可能不是期望行为
11. **无批处理模式** — 无法从 stdin 管道输入命令
12. **无远程 CLI** — 仅本地；无 SSH 或网络访问
