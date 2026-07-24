package com.example.cli;

import com.example.cli.interaction.CommandProcessor;
import com.example.cli.interaction.OutputFormatter;
import com.example.cli.interaction.UserInputParser;
import com.example.core.context.ContextManager;
import com.example.core.harness.HarnessOrchestrator;
import com.example.core.harness.TaskExecutor;
import com.example.core.harness.MessageHandler;
import com.example.core.llm.*;
import com.example.core.loop.LoopManager;
import com.example.core.prompt.PromptManager;
import com.example.core.prompt.PromptRegistry;
import com.example.core.tool.*;
import com.example.management.config.ConfigService;
import com.example.management.config.ConfigServiceImpl;
import com.example.management.memory.*;
import com.example.management.model.ModelManager;
import com.example.management.model.ModelManagerImpl;
import com.example.management.session.SessionManager;
import com.example.management.session.SessionManagerImpl;
import com.example.management.skill.SkillManager;
import com.example.management.skill.SkillManagerImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring配置类
 * 配置所有模块的Bean
 */
@Configuration
public class AppConfig {

    private static final String BASE_DIR = System.getProperty("user.dir");

    // ==================== 核心模块 ====================

    @Bean
    public PromptRegistry promptRegistry() {
        return new PromptRegistry();
    }

    @Bean
    public PromptManager promptManager(PromptRegistry promptRegistry) {
        return new PromptManager(promptRegistry);
    }

    @Bean
    public ContextManager contextManager() {
        return new ContextManager();
    }

    @Bean
    public TaskExecutor taskExecutor() {
        return new TaskExecutor();
    }

    @Bean
    public MessageHandler messageHandler(ContextManager contextManager) {
        return new MessageHandler(contextManager);
    }

    // ==================== LLM 客户端 ====================

    @Bean
    public ModelRegistry modelRegistry() {
        return new ModelRegistry();
    }

    @Bean
    public ApiKeyStore apiKeyStore() {
        return new ApiKeyStore();
    }

    @Bean
    public LLMClientFactory llmClientFactory(ModelRegistry modelRegistry, ApiKeyStore apiKeyStore) {
        return new LLMClientFactory(modelRegistry, apiKeyStore);
    }

    // ==================== 工具系统 ====================

    @Bean
    public ToolRegistry toolRegistry() {
        ToolRegistry registry = new ToolRegistry();
        registry.register(new FileReadTool(BASE_DIR));
        registry.register(new FileWriteTool(BASE_DIR));
        registry.register(new EditTool(BASE_DIR));
        registry.register(new ShellTool(BASE_DIR));
        registry.register(new CodeSearchTool(BASE_DIR));
        registry.register(new GitTool(BASE_DIR));
        return registry;
    }

    @Bean
    public SecurityGuard securityGuard() {
        return new SecurityGuard(BASE_DIR);
    }

    @Bean
    public ToolExecutor toolExecutor(ToolRegistry toolRegistry, SecurityGuard securityGuard) {
        return new ToolExecutor(toolRegistry, securityGuard);
    }

    @Bean
    public HarnessOrchestrator harnessOrchestrator(TaskExecutor taskExecutor, MessageHandler messageHandler,
                                                     PromptManager promptManager, ContextManager contextManager,
                                                     ToolExecutor toolExecutor, LLMClientFactory llmClientFactory) {
        return new HarnessOrchestrator(taskExecutor, messageHandler, promptManager, contextManager, toolExecutor, llmClientFactory);
    }

    @Bean
    public LoopManager loopManager() {
        return new LoopManager();
    }

    // ==================== 管理模块 ====================

    @Bean
    public EmbeddingService embeddingService() {
        return new SimpleEmbeddingService();
    }

    @Bean
    public VectorStorage vectorStorage(EmbeddingService embeddingService) {
        return new InMemoryVectorStorage(embeddingService);
    }

    @Bean
    public LongTermStorage longTermStorage() {
        return new FileStorage();
    }

    @Bean
    public MemoryManager memoryManager(LongTermStorage longTermStorage, VectorStorage vectorStorage) {
        return new MemoryManagerImpl(longTermStorage, vectorStorage);
    }

    @Bean
    public SessionManager sessionManager(MemoryManager memoryManager) {
        return new SessionManagerImpl(memoryManager);
    }

    @Bean
    public ModelManager modelManager() {
        return new ModelManagerImpl();
    }

    @Bean
    public SkillManager skillManager() {
        return new SkillManagerImpl();
    }

    @Bean
    public ConfigService configService() {
        return new ConfigServiceImpl();
    }

    // ==================== CLI模块 ====================

    @Bean
    public UserInputParser userInputParser() {
        return new UserInputParser();
    }

    @Bean
    public OutputFormatter outputFormatter() {
        return new OutputFormatter();
    }

    @Bean
    public CommandProcessor commandProcessor(
            UserInputParser userInputParser,
            OutputFormatter outputFormatter,
            PromptManager promptManager,
            ContextManager contextManager,
            HarnessOrchestrator harnessOrchestrator,
            SessionManager sessionManager,
            ModelManager modelManager,
            MemoryManager memoryManager,
            SkillManager skillManager) {
        return new CommandProcessor(
            userInputParser,
            outputFormatter,
            promptManager,
            contextManager,
            harnessOrchestrator,
            sessionManager,
            modelManager,
            memoryManager,
            skillManager
        );
    }
}
