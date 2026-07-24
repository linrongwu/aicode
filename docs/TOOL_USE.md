[中文版本](TOOL_USE_zh.md)

# Tool Use System

## Overview

The tool system enables the LLM to interact with the file system, execute shell commands, search code, and perform git operations. It uses a custom XML-like format for tool calls, with a parser to extract calls from LLM responses and a security guard to validate operations before execution.

## Components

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
│                     Tool (interface)                        │
│  getName() → String                                         │
│  getDescription() → String                                  │
│  getParameterSchema() → String                              │
│  execute(params) → ToolResult                               │
└─────────────────────────────────────────────────────────────┘
```

## 6 Tools

```
┌──────────────────────────────────────────────────────────────┐
│                    Registered Tools                           │
├────────────┬─────────────────────────────────────────────────┤
│ read_file  │ Read file contents                              │
│            │ Params: {file_path: string}                     │
│            │ Returns: "File: path (N lines)\ncontent"        │
├────────────┼─────────────────────────────────────────────────┤
│ write_file │ Write/create file                               │
│            │ Params: {file_path: string, content: string}    │
│            │ Returns: "Written N chars to path"              │
├────────────┼─────────────────────────────────────────────────┤
│ edit_file  │ Find and replace in file                        │
│            │ Params: {file_path, old_string, new_string}     │
│            │ Returns: "Edited path (replaced N occurrences)" │
│            │ Note: Requires exact match, unique occurrence   │
├────────────┼─────────────────────────────────────────────────┤
│ shell      │ Execute shell command                           │
│            │ Params: {command: string}                       │
│            │ Returns: stdout/stderr output                   │
│            │ Timeout: 30s default                            │
│            │ OS-aware: cmd /c (Win) or sh -c (Unix)          │
├────────────┼─────────────────────────────────────────────────┤
│ search_code│ Regex search in code files                      │
│            │ Params: {pattern: string, file_pattern: string} │
│            │ Default file_pattern: "*.java"                  │
│            │ Returns: "file:line content" (max 100 results)  │
├────────────┼─────────────────────────────────────────────────┤
│ git        │ Git operations                                  │
│            │ Params: {action: string, args: string}          │
│            │ Actions: status, diff, log, branch, add,        │
│            │          commit, checkout, push, pull            │
│            │ Timeout: 30s                                    │
└────────────┴─────────────────────────────────────────────────┘
```

## Tool Call Format

```
LLM Response containing tool calls:

"I'll create a binary search implementation.

<tool name=\"write_file\" arguments={\"file_path\": \"src/Search.java\", \"content\": \"public class Search {\\n  public static int binarySearch(int[] arr, int target) {\\n    // implementation\\n  }\\n}\"} />

<tool name=\"shell\" arguments={\"command\": \"javac src/Search.java\"} />

Now let me verify it compiles."

Tool calls extracted:
  1. write_file {file_path: "src/Search.java", content: "..."}
  2. shell {command: "javac src/Search.java"}
```

## Tool Execution Flow

```
HarnessOrchestrator.processMessage()
    │
    ├──► LLM returns response with <tool> tags
    │
    ├──► toolExecutor.hasToolCalls(response)
    │       └──► ToolCallParser.hasToolCalls(response)
    │               └──► TOOL_PATTERN.matcher(response).find()
    │
    ├──► toolExecutor.executeToolCalls(response)
    │       │
    │       ├──► ToolCallParser.parse(response)
    │       │       │
    │       │       └──► Regex: <tool name="([^"]+)" arguments={([^}]*)} />
    │       │               │
    │       │               ├──► extract toolName
    │       │               └──► parseSimpleJson(argsJson)
    │       │                       └──► Pattern: "key": "value"
    │       │
    │       ├──► For each ToolCall:
    │       │       │
    │       │       ├──► registry.get(toolName)
    │       │       │       └──► Optional<Tool>
    │       │       │
    │       │       ├──► securityGuard.check(toolName, arguments)
    │       │       │       │
    │       │       │       ├──► shell → checkShell(command)
    │       │       │       │       ├── Blocked commands blacklist
    │       │       │       │       └── Dangerous pattern regex
    │       │       │       │
    │       │       │       ├──► write_file/edit_file → checkFileWrite(path)
    │       │       │       │       ├── Path traversal check (..)
    │       │       │       │       └── System file check (/etc/passwd, /proc/, etc.)
    │       │       │       │
    │       │       │       ├──► read_file → checkFileRead(path)
    │       │       │       │       └── Path traversal check (warn only)
    │       │       │       │
    │       │       │       └──► git → checkGit(action, args)
    │       │       │               └── Block git push --force
    │       │       │
    │       │       ├──► SafetyCheck.blocked → skip with warning
    │       │       ├──► SafetyCheck.warn → proceed with warning
    │       │       └──► SafetyCheck.ok → proceed
    │       │
    │       │       └──► tool.execute(arguments) → ToolResult
    │       │
    │       └──► results.append("[toolName] output\n")
    │
    ├──► toolExecutor.stripToolCalls(response)
    │       └──► Removes <tool ... /> tags from response
    │
    └──► Feed tool results back to LLM as user message
```

## Security Guard

```
┌─────────────────────────────────────────────────────────────┐
│                    SecurityGuard                             │
├─────────────────────────────────────────────────────────────┤
│ Blocked Commands (Shell):                                    │
│   rm -rf /, rm -rf /*, mkfs, dd if=, fork bomb,            │
│   chmod -R 777 /, wget, curl|sh, shutdown, reboot,         │
│   halt, init 0, init 6, > /dev/sda                         │
│                                                             │
│ Dangerous Patterns (Regex):                                  │
│   rm\s+-rf\s+[/~], :\(\)\s*\{, mkfs, dd\s+if=,            │
│   chmod\s+-R\s+777\s+/, /dev/sd                           │
│                                                             │
│ Path Traversal (File Operations):                            │
│   \.\.[\\/], \.\.                                           │
│                                                             │
│ System Files (Write):                                        │
│   /etc/passwd, /etc/shadow, /etc/hosts, /proc/, /sys/      │
│                                                             │
│ Git Safety:                                                  │
│   Block: git push --force                                   │
└─────────────────────────────────────────────────────────────┘
```

## Tool Result Format

```java
public record ToolResult(boolean success, String output, String error) {
    // Success:
    //   ToolResult.ok("Written 245 chars to src/Main.java")
    //
    // Failure:
    //   ToolResult.fail("File not found: src/Missing.java")
    //
    // Display:
    //   "[write_file] Written 245 chars to src/Main.java"
    //   "[shell] ERROR: Exit code 1:\ncompilation failed"
}
```

## Tool Registration (Spring Config)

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

## Known Limitations

1. **Custom tool-call format** - Uses `<tool>` XML tags instead of standard function-calling API
2. **Regex-based parsing** - ToolCallParser uses regex; may fail on complex nested JSON in arguments
3. **No argument validation** - Tools don't validate parameter types beyond null checks
4. **Shell command injection risk** - ShellTool passes command string directly to OS shell
5. **No file size limits** - read_file loads entire file into memory
6. **No directory listing tool** - LLM must use shell for ls/dir commands
7. **Search limited to 100 results** - CodeSearchTool caps at 100 matches
8. **No tool-call parallelism** - Tools execute sequentially even when independent
9. **EditTool requires unique match** - Fails if old_string appears multiple times
10. **GitTool is command-limited** - Only maps predefined git actions
11. **No sandbox** - Tools have full access to file system (within SecurityGuard limits)
12. **No tool-call logging** - No audit trail of which tools were called with what arguments
