[中文版本](CLI_COMMANDS_zh.md)

# CLI Commands

## Overview

AI Code Agent provides a CLI interface with slash commands for session management, model switching, API key configuration, and skill management. The CLI uses a read-eval-print loop with streaming output support and ANSI color formatting.

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                 AiCodeCliApplication                         │
│  main() → Spring Context → CommandProcessor                  │
│                                                             │
│  REPL Loop:                                                 │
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
│  Starts with "/" → parseCommand()                           │
│  Otherwise → ParsedCommand(MESSAGE, {content: input})      │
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
│  formatAIResponse(response) → bordered text                 │
└─────────────────────────────────────────────────────────────┘
```

## Command Types

```java
public enum CommandType {
    NONE,      // Empty input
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
    EXIT,      // /exit or /quit
    MESSAGE,   // Any non-command text
    UNKNOWN    // Unrecognized command
}
```

## All Commands

### /help - Display Help

```
aicode> /help

Available Commands:
────────────────────────────────────────
/help                  Show help information
/clear                 Clear screen
/status                Show current status
/exit                  Exit program

Session Management:
/list                  List all sessions
/new <name>            Create new session
/switch <id>           Switch session

Model Management:
/models                List available models
/model <id>            Switch model

API Key Management:
/key list              View key configuration status
/key set <provider> <key>  Configure API Key
/key remove <provider> Remove API Key

Skill Management:
/skill list            List all skills
/skill info <id>       View skill details
/skill run <id>        Execute skill
────────────────────────────────────────
Enter plain text to chat with AI
```

### /models - List Available Models

```
aicode> /models

Available Models:
─────────────────────────────────────
   glm-4-flash
   glm-4
 * gpt-4
   gpt-3.5-turbo
   claude-3-opus
─────────────────────────────────────

(* = currently active model)
```

### /model - Switch Model

```
aicode> /model gpt-4
✓ Switched to model: gpt-4

aicode> /model nonexistent
✗ Error: Model not found: nonexistent
```

Implementation:
```java
private String handleModel(ParsedCommand command) {
    String target = command.getTarget();
    modelManager.switchModel(target);
    harnessOrchestrator.setCurrentModel(target);  // Sync with core
    return outputFormatter.formatSuccess("Switched to model: " + target);
}
```

### /new - Create Session

```
aicode> /new project-alpha
✓ Created and switched to session: project-alpha

aicode> /new
✗ Error: Usage: /new <session-name>
```

### /switch - Switch Session

```
aicode> /list

Sessions:
─────────────────────────────────────
  project-alpha
 * default
  bug-fixes
─────────────────────────────────────

aicode> /switch project-alpha
✓ Switched to session: project-alpha
```

### /delete - Delete Session

```
aicode> /delete bug-fixes
✓ Deleted session: bug-fixes
```

### /list - List Sessions

```
aicode> /list

Sessions:
─────────────────────────────────────
 * project-alpha
   default
─────────────────────────────────────

(* = current session)
```

### /key - API Key Management

```
aicode> /key list

API Key Status:
──────────────────────────────────────
  zhipu        ✓ Configured
  openai       ✗ Not configured
  deepseek     ✗ Not configured
  claude       ✗ Not configured
  moonshot     ✗ Not configured
  ollama       N/A (local)
──────────────────────────────────────
Use /key set <provider> <key> to configure.

aicode> /key set openai sk-xxxxxxxxxxxx
✓ API Key saved for openai (stored locally at ~/.aicode/keys.json)

aicode> /key remove openai
✓ API Key removed for openai
```

### /skill - Skill Management

```
aicode> /skill list

Available Skills:
──────────────────────────────────────
  code-generation     Code Generation
  code-review         Code Review
  code-debug          Code Debug
──────────────────────────────────────

aicode> /skill info code-generation

Skill: code-generation
Name: Code Generation
Description: Generate code based on requirements
Category: CODE
Type: GENERATION
Enabled: Yes

aicode> /skill run code-generation
✓ Skill executed successfully
```

### /status - Show Current Status

```
aicode> /status

┌─────────────────────────────────────┐
│           Current Status             │
├─────────────────────────────────────┤
│  Session: project-alpha              │
│  Model:   glm-4-flash               │
└─────────────────────────────────────┘
```

### /clear - Clear Screen

```
aicode> /clear
[ANSI escape: \033[2J\033[H]
```

### /exit - Exit Program

```
aicode> /exit

Goodbye! Thank you for using AI Code Agent.
```

Implementation:
```java
private String handleExit() {
    Session currentSession = sessionManager.getCurrentSession();
    if (currentSession != null && !currentSession.getMessages().isEmpty()) {
        sessionManager.archiveSession(currentSession.getSessionId());
    }
    return "Goodbye! Thank you for using AI Code Agent.";
}
```

## Message Handling (Streaming)

```
aicode> Write a hello world in Java

[Cyan output - streamed token by token]
──────────────────────────────────────────────────────────
Here's a simple Hello World program in Java:

public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, World!");
    }
}
──────────────────────────────────────────────────────────
```

Streaming implementation:
```java
if (command.getType() == CommandType.MESSAGE) {
    System.out.print("\033[36m");  // Cyan color
    String result = commandProcessor.processCommandStreaming(input, token -> {
        System.out.print(token);
        System.out.flush();
    });
    System.out.println("\033[0m");  // Reset color
}
```

## Input Parsing Rules

```
UserInputParser.parseInput(input)
    │
    ├──► null or empty → ParsedCommand(NONE)
    │
    ├──► Starts with "/" → parseCommand()
    │       │
    │       ├── Split by whitespace (max 2 parts)
    │       ├── commandStr = first part (lowercase)
    │       ├── argsStr = rest
    │       │
    │       ├── Target commands (/switch, /delete, /model, /new):
    │       │   args = {"target": argsStr}
    │       │
    │       └── Other commands (/skill, /key):
    │           args = {"content": argsStr}
    │           (also supports --key value format)
    │
    └──► Otherwise → ParsedCommand(MESSAGE, {"content": input})
```

## Known Limitations

1. **No tab completion** - No autocomplete for commands or file paths
2. **No command history** - Previous commands not saved
3. **No multi-line input** - Each line is a separate command
4. **No streaming for tool results** - Tool output appears after full response
5. **ANSI colors hardcoded** - No color theme configuration
6. **No input validation** - Commands don't validate argument format consistently
7. **No /undo command** - Can't undo last action
8. **No /history command** - Can't view conversation history
9. **No /export command** - Can't export conversation to file
10. **Exit auto-archives** - Current session archived on /exit; may not be desired
11. **No batch mode** - Can't pipe commands from stdin
12. **No remote CLI** - Local only; no SSH or network access
