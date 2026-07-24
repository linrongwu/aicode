package com.example.cli;

import com.example.cli.interaction.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * AI Code Agent CLI 启动类
 */
public class AiCodeCliApplication {

    public static void main(String[] args) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
        CommandProcessor commandProcessor = context.getBean(CommandProcessor.class);
        UserInputParser inputParser = context.getBean(UserInputParser.class);

        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║              AI Code Agent v1.0.0                      ║");
        System.out.println("║              Intelligent Code Generation Tool          ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("Type /help for available commands.");
        System.out.println();

        java.util.Scanner scanner = new java.util.Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.print("aicode> ");
            String input = scanner.nextLine();

            if (input == null || input.trim().isEmpty()) {
                continue;
            }

            ParsedCommand command = inputParser.parseInput(input);

            if (command.getType() == CommandType.MESSAGE) {
                // 流式输出：逐 token 打印
                System.out.print("\033[36m");  // 青色
                String result = commandProcessor.processCommandStreaming(input, token -> {
                    System.out.print(token);
                    System.out.flush();
                });
                System.out.println("\033[0m");  // 重置颜色
                if (result != null && !result.isEmpty()) {
                    // 工具调用结果单独输出
                }
            } else {
                String result = commandProcessor.processCommand(input);
                System.out.println(result);
            }

            if (input.trim().equals("/exit")) {
                running = false;
            }
        }

        System.out.println("\nGoodbye! Thank you for using AI Code Agent.");
        context.close();
    }
}
