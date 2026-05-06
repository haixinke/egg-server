package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

import java.time.Duration;
import java.util.stream.Stream;

/**
 * 豆包（Doubao）LLM Provider实现（重构版）
 */
@Slf4j
@RequiredArgsConstructor
public class DoubaoLLMProvider implements LLMProvider {

    private final LlmProperties.ProviderConfig config;
    private final String model;
    private final WebClient.Builder webClientBuilder;

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private volatile WebClient webClient;
    private final Object webClientLock = new Object();

    /**
     * 延迟初始化WebClient（线程安全）
     */
    private WebClient getWebClient() {
        if (webClient == null) {
            synchronized (webClientLock) {
                if (webClient == null) {
                    webClient = webClientBuilder
                            .build()
                            .mutate()
                            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                            .build();
                }
            }
        }
        return webClient;
    }

    @Override
    public String getProviderName() {
        return "doubao";
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        try {
            String apiUrl = config.getApiUrl() != null ? config.getApiUrl() : getDefaultApiUrl();
            String requestBody = buildRequestBody(request);

            log.debug("调用豆包API: {}, 模型: {}", apiUrl, model);

            String responseBody = getWebClient().post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(config.getTimeout()));

            if (responseBody == null || responseBody.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空响应");
            }

            return parseResponse(responseBody);

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包API失败", e);
            throw LLMException.networkError("调用豆包 Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        // TODO: 实现流式调用
        throw new UnsupportedOperationException("豆包流式调用暂未实现");
    }

    private String getDefaultApiUrl() {
        return "https://ark.cn-beijing.volces.com/api/v3/chat/completions";
    }

    private String buildRequestBody(LLMRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.getModel() != null ? request.getModel() : model);

            ArrayNode messages = root.putArray("messages");
            for (LLMMessage msg : request.getMessages()) {
                ObjectNode msgNode = messages.addObject();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
            }

            double temp = request.getTemperature() != null
                    ? request.getTemperature()
                    : config.getTemperature();
            root.put("temperature", temp);
            root.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());
            root.put("top_p", config.getTopP());
            root.put("stream", false);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw LLMException.apiError("构建请求JSON失败: " + e.getMessage());
        }
    }

    private LLMResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.has("error")) {
                JsonNode error = root.get("error");
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                throw LLMException.apiError("豆包 API错误: " + message);
            }

            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw LLMException.invalidResponse("响应中没有选择项");
            }

            JsonNode message = choices.get(0).get("message");
            String content = message != null && message.has("content") ? message.get("content").asText() : null;
            if (content == null || content.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空内容");
            }

            String finishReason = choices.get(0).has("finish_reason")
                    ? choices.get(0).get("finish_reason").asText() : "stop";

            log.debug("豆包API调用成功，内容长度: {}", content.length());

            return LLMResponse.builder()
                    .content(content)
                    .model(model)
                    .finishReason(finishReason)
                    .build();
        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            throw LLMException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }
}
