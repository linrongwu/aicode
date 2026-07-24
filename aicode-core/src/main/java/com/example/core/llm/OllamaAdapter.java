package com.example.core.llm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Flow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Ollama 本地模型适配器
 */
public class OllamaAdapter implements LLMClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:11434";

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaAdapter(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    public OllamaAdapter() {
        this(DEFAULT_BASE_URL);
    }

    @Override
    public String getProviderName() { return "ollama"; }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            String requestBody = buildRequestBody(request, false);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/chat"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(300))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("Ollama error " + response.statusCode() + ": " + response.body());
            }

            return parseResponse(response.body());
        } catch (Exception e) {
            throw new RuntimeException("Ollama API call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void chatStream(ChatRequest request, Flow.Subscriber<String> tokenSubscriber) {
        try {
            String requestBody = buildRequestBody(request, true);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/chat"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(300))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<java.io.InputStream> response = httpClient.send(httpRequest,
                HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != 200) {
                String error = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                tokenSubscriber.onError(new RuntimeException("Ollama error " + response.statusCode() + ": " + error));
                return;
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank()) continue;
                    JsonNode node = objectMapper.readTree(line);

                    // Ollama 流式：每行一个完整 JSON，done=false 时有 message.content
                    boolean done = node.at("/done").asBoolean(false);
                    if (done) break;

                    String content = node.at("/message/content").asText("");
                    if (!content.isEmpty()) {
                        tokenSubscriber.onNext(content);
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
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.model());
            root.put("stream", stream);

            ObjectNode options = objectMapper.createObjectNode();
            options.put("temperature", request.temperature());
            options.put("num_predict", request.maxTokens());
            root.set("options", options);

            ArrayNode messages = root.putArray("messages");
            for (ChatMessage msg : request.messages()) {
                ObjectNode m = messages.addObject();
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
            String content = root.at("/message/content").asText("");
            String model = root.at("/model").asText(null);
            int promptTokens = root.at("/prompt_eval_count").asInt(0);
            int completionTokens = root.at("/eval_count").asInt(0);

            return new ChatResponse(content, model, promptTokens, completionTokens, "stop");
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse response: " + e.getMessage(), e);
        }
    }
}
