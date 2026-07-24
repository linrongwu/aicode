package com.example.core.llm;

import java.util.List;

/**
 * 统一聊天请求
 */
public record ChatRequest(
    String model,
    List<ChatMessage> messages,
    double temperature,
    int maxTokens,
    boolean stream
) {
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String model = "gpt-4";
        private List<ChatMessage> messages = List.of();
        private double temperature = 0.7;
        private int maxTokens = 4096;
        private boolean stream = false;

        public Builder model(String model) { this.model = model; return this; }
        public Builder messages(List<ChatMessage> messages) { this.messages = messages; return this; }
        public Builder temperature(double temperature) { this.temperature = temperature; return this; }
        public Builder maxTokens(int maxTokens) { this.maxTokens = maxTokens; return this; }
        public Builder stream(boolean stream) { this.stream = stream; return this; }

        public ChatRequest build() {
            return new ChatRequest(model, messages, temperature, maxTokens, stream);
        }
    }
}
