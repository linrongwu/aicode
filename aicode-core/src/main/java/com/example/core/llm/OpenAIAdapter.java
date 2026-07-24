package com.example.core.llm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Flow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * OpenAI 兼容适配器
 * 支持 OpenAI / DeepSeek / Moonshot / 任何 OpenAI 兼容 API
 */
public class OpenAIAdapter implements LLMClient {

    private final String apiKey;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAIAdapter(String apiKey, String baseUrl) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    public OpenAIAdapter(String apiKey) {
        this(apiKey, "https://api.openai.com");
    }

    @Override
    public String getProviderName() { return "openai"; }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            String requestBody = buildRequestBody(request, false);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("API error " + response.statusCode() + ": " + response.body());
            }

            return parseResponse(response.body());
        } catch (Exception e) {
            throw new RuntimeException("OpenAI API call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void chatStream(ChatRequest request, Flow.Subscriber<String> tokenSubscriber) {
        try {
            String requestBody = buildRequestBody(request, true);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<java.io.InputStream> response = httpClient.send(httpRequest,
                HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != 200) {
                String error = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                tokenSubscriber.onError(new RuntimeException("API error " + response.statusCode() + ": " + error));
                return;
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) break;

                        JsonNode node = objectMapper.readTree(data);
                        JsonNode delta = node.at("/choices/0/delta/content");
                        if (!delta.isMissingNode() && !delta.isNull()) {
                            tokenSubscriber.onNext(delta.asText());
                        }
                    }
                }
                tokenSubscriber.onComplete();
            }
        } catch (Exception e) {
            tokenSubscriber.onError(e);
        }
    }

    private String buildRequestBody(ChatRequest request, boolean stream) {
        try {
            var root = objectMapper.createObjectNode();
            root.put("model", request.model());
            root.put("temperature", request.temperature());
            root.put("max_tokens", request.maxTokens());
            root.put("stream", stream);

            var messages = root.putArray("messages");
            for (ChatMessage msg : request.messages()) {
                var m = messages.addObject();
                m.put("role", msg.role());
                m.put("content", msg.content());
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private ChatResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.at("/choices/0/message/content").asText("");
            String model = root.at("/model").asText(null);
            int promptTokens = root.at("/usage/prompt_tokens").asInt(0);
            int completionTokens = root.at("/usage/completion_tokens").asInt(0);
            String finishReason = root.at("/choices/0/finish_reason").asText("stop");

            return new ChatResponse(content, model, promptTokens, completionTokens, finishReason);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse response: " + e.getMessage(), e);
        }
    }
}
