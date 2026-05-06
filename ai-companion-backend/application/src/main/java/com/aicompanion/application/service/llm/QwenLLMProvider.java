package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * 通义千问（Qwen）LLM Provider实现
 * <p>
 * 对接阿里云DashScope OpenAI兼容API
 * API文档：https://help.aliyun.com/zh/model-studio/developer-reference/use-qwen-by-calling-api
 *
 * @author AI Companion Team
 */
@Slf4j
public class QwenLLMProvider implements LLMProvider, AutoCloseable {

    private volatile WebClient webClient;

    private final LlmProperties.ProviderConfig config;
    private final String model;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * 构造函数
     *
     * @param config 供应商配置
     * @param model 模型名称
     * @param webClientBuilder WebClient构建器
     * @param ObjectMapper JSON序列化器
     */
    public QwenLLMProvider(LlmProperties.ProviderConfig config, String model,
                          WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config不能为空");
        this.model = Objects.requireNonNull(model, "model不能为空");
        this.webClientBuilder = Objects.requireNonNull(webClientBuilder, "webClientBuilder不能为空");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper不能为空");
    }

    /**
     * 获取WebClient（延迟初始化）
     *
     * @return WebClient实例
     */
    private WebClient getWebClient() {
        if (webClient == null) {
            synchronized (this) {
                if (webClient == null) {
                    this.webClient = webClientBuilder.build();
                    log.info("Qwen WebClient延迟初始化成功，model={}", model);
                }
            }
        }
        return webClient;
    }

    /**
     * 获取默认API URL
     *
     * @return API URL
     */
    private String getDefaultApiUrl() {
        return "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        if (!isAvailable()) {
            throw LLMException.apiUnavailable("通义千问 LLM服务不可用：API Key未配置");
        }

        try {
            String requestBody = buildRequestBody(request);

            if (log.isDebugEnabled()) {
                log.debug("===== Qwen LLM请求开始 =====");
                log.debug("model={}, temperature={}, maxTokens={}, topP={}",
                        request.getModel() != null ? request.getModel() : this.model,
                        request.getTemperature() != null ? request.getTemperature() : config.getTemperature(),
                        request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens(),
                        request.getTopP() != null ? request.getTopP() : config.getTopP());
                for (int i = 0; i < request.getMessages().size(); i++) {
                    var msg = request.getMessages().get(i);
                    log.debug("[message {}] role={}\n{}", i, msg.getRole(), msg.getContent());
                }
                log.debug("===== Qwen LLM请求结束 =====");
            }

            String apiUrl = config.getApiUrl() != null ? config.getApiUrl() : getDefaultApiUrl();

            long apiStart = System.currentTimeMillis();
            String responseBody = getWebClient().post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(java.time.Duration.ofSeconds(config.getTimeout()));
            long elapsed = System.currentTimeMillis() - apiStart;

            log.info("[PERF]     LLM API调用(model={}): {}ms",
                    request.getModel() != null ? request.getModel() : this.model, elapsed);

            if (responseBody == null || responseBody.isBlank()) {
                throw LLMException.invalidResponse("通义千问 API返回空响应");
            }

            return parseResponse(responseBody);

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用通义千问 Chat API失败", e);
            throw LLMException.networkError("调用通义千问 Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        throw new UnsupportedOperationException("流式调用暂未实现");
    }

    @Override
    public String getProviderName() {
        return "qwen";
    }

    public boolean isAvailable() {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    private String buildRequestBody(LLMRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.getModel() != null ? request.getModel() : this.model);

            ArrayNode messages = root.putArray("messages");
            for (LLMMessage msg : request.getMessages()) {
                ObjectNode msgNode = messages.addObject();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
            }

            root.put("temperature",
                    request.getTemperature() != null ? request.getTemperature() : config.getTemperature());
            root.put("max_tokens",
                    request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());
            root.put("top_p",
                    request.getTopP() != null ? request.getTopP() : config.getTopP());
            root.put("stream", false);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求JSON失败", e);
        }
    }

    /**
     * 清理资源
     *
     * 释放WebClient持有的连接池等资源
     */
    @Override
    public void close() {
        webClient = null;
        log.debug("QwenLLMProvider资源已释放");
    }

    private LLMResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            // 检查API错误
            if (root.has("error")) {
                JsonNode error = root.get("error");
                String code = error.has("code") ? error.get("code").asText() : "unknown";
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                log.error("通义千问 API错误: code={}, message={}", code, message);
                throw mapApiError(code, message);
            }

            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw LLMException.invalidResponse("响应中没有选择项");
            }

            JsonNode firstChoice = choices.get(0);
            JsonNode message = firstChoice.get("message");
            String content = message != null && message.has("content")
                    ? message.get("content").asText() : null;
            String finishReason = firstChoice.has("finish_reason")
                    ? firstChoice.get("finish_reason").asText() : null;

            // 解析usage
            LLMResponse.Usage usage = null;
            if (root.has("usage")) {
                JsonNode usageNode = root.get("usage");
                usage = LLMResponse.Usage.builder()
                        .promptTokens(usageNode.has("prompt_tokens") ? usageNode.get("prompt_tokens").asInt() : null)
                        .completionTokens(usageNode.has("completion_tokens") ? usageNode.get("completion_tokens").asInt() : null)
                        .totalTokens(usageNode.has("total_tokens") ? usageNode.get("total_tokens").asInt() : null)
                        .build();
            }

            String responseModel = root.has("model") ? root.get("model").asText() : this.model;

            return LLMResponse.builder()
                    .content(content)
                    .model(responseModel)
                    .usage(usage)
                    .finishReason(finishReason)
                    .build();

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析通义千问 API响应失败: {}", responseBody, e);
            throw LLMException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }

    private LLMException mapApiError(String code, String message) {
        return switch (code) {
            case "InvalidApiKey", "AuthenticationError" -> LLMException.authFailed(message);
            case "RateLimitExceeded", "QuotaExhausted" -> LLMException.rateLimitExceeded(message);
            case "InsufficientQuota" -> LLMException.insufficientQuota(message);
            default -> LLMException.apiError("API错误[" + code + "]: " + message);
        };
    }
}
