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
 * Anthropic Claude 适配器
 */
public class ClaudeAdapter implements LLMClient {

    private static final String DEFAULT_BASE_URL = "https://api.anthropic.com";
    private static final String API_VERSION = "2023-06-01";

    private final String apiKey;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ClaudeAdapter(String apiKey, String baseUrl) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    public ClaudeAdapter(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL);
    }

    @Override
    public String getProviderName() { return "claude"; }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            String requestBody = buildRequestBody(request, false);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", API_VERSION)
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("API error " + response.statusCode() + ": " + response.body());
            }

            return parseResponse(response.body());
        } catch (Exception e) {
            throw new RuntimeException("Claude API call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void chatStream(ChatRequest request, Flow.Subscriber<String> tokenSubscriber) {
        try {
            String requestBody = buildRequestBody(request, true);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/messages"))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", API_VERSION)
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
                        String type = node.at("/type").asText("");
                        if ("content_block_delta".equals(type)) {
                            String text = node.at("/delta/text").asText("");
                            if (!text.isEmpty()) {
                                tokenSubscriber.onNext(text);
                            }
                        }
                    }
                }
                tokenSubscriber.onComplete();
            }
        } catch (Exception e) {
            tokenSubscriber.onError(e);
        }
    }

    /**
     * Claude API 的消息格式和 OpenAI 不同：
     * - system 是独立的顶层参数
     * - content 是 content block 数组
     */
    private String buildRequestBody(ChatRequest request, boolean stream) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.model());
            root.put("max_tokens", request.maxTokens());
            root.put("stream", stream);

            // 提取 system 消息
            StringBuilder systemPrompt = new StringBuilder();
            ArrayNode messagesArray = root.putArray("messages");

            for (ChatMessage msg : request.messages()) {
                if ("system".equals(msg.role())) {
                    if (!systemPrompt.isEmpty()) systemPrompt.append("\n");
                    systemPrompt.append(msg.content());
                } else {
                    ObjectNode m = messagesArray.addObject();
                    m.put("role", msg.role());
                    m.put("content", msg.content());
                }
            }

            if (!systemPrompt.isEmpty()) {
                root.put("system", systemPrompt.toString());
            }

            if (request.temperature() != 0) {
                root.put("temperature", request.temperature());
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private ChatResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            // Claude 返回 content 数组，取第一个 text block
            StringBuilder content = new StringBuilder();
            JsonNode contentArray = root.at("/content");
            if (contentArray.isArray()) {
                for (JsonNode block : contentArray) {
                    if ("text".equals(block.at("/type").asText())) {
                        content.append(block.at("/text").asText());
                    }
                }
            }

            String model = root.at("/model").asText(null);
            int promptTokens = root.at("/usage/input_tokens").asInt(0);
            int completionTokens = root.at("/usage/output_tokens").asInt(0);
            String stopReason = root.at("/stop_reason").asText("stop");

            return new ChatResponse(content.toString(), model, promptTokens, completionTokens, stopReason);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse response: " + e.getMessage(), e);
        }
    }
}
