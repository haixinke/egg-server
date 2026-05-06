package com.aicompanion.application.service.embedding;

import com.aicompanion.infrastructure.config.EmbeddingProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 豆包（Doubao）Embedding Provider实现
 * <p>
 * 对接火山方舟 OpenAI 兼容 Embedding API
 * API文档：https://www.volcengine.com/docs/82379/1521766
 *
 * @author AI Companion Team
 */
@Slf4j
public class DoubaoEmbeddingProvider implements EmbeddingProvider {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final EmbeddingProperties.EmbeddingProviderConfig config;

    private static final int DIMENSION = 1024;

    public DoubaoEmbeddingProvider(EmbeddingProperties.EmbeddingProviderConfig config,
                                    WebClient.Builder webClientBuilder) {
        this.config = config;
        this.webClient = webClientBuilder.build();
        this.objectMapper = new ObjectMapper();
        log.info("豆包 Embedding Provider创建成功，model={}", config.getModel());
    }

    @Override
    public float[] embed(String text) {
        validateText(text);

        if (!isAvailable()) {
            throw new RuntimeException("豆包 Embedding服务不可用：API Key未配置");
        }

        try {
            String requestBody = buildRequestBody(List.of(text));

            log.info("调用豆包 Embedding API: model={}, dimensions={}", config.getModel(), DIMENSION);

            int timeout = config.getTimeout() != null ? config.getTimeout() : 30;
            long apiStart = System.currentTimeMillis();
            String responseBody = webClient.post()
                    .uri(config.getApiUrl())
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(timeout));
            long elapsed = System.currentTimeMillis() - apiStart;

            log.info("[PERF]     豆包 Embedding API调用: {}ms", elapsed);

            return parseSingleResponse(responseBody);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包 Embedding API失败", e);
            throw new RuntimeException("调用豆包 Embedding API失败: " + e.getMessage());
        }
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("文本列表不能为空");
        }

        if (!isAvailable()) {
            throw new RuntimeException("豆包 Embedding服务不可用：API Key未配置");
        }

        // 多模态端点不支持真正的批量，逐条调用并聚合结果
        log.info("调用豆包 Embedding API（批量，逐条）: model={}, count={}, dimensions={}",
                config.getModel(), texts.size(), DIMENSION);

        int timeout = config.getTimeout() != null ? config.getTimeout() : 30;
        long apiStart = System.currentTimeMillis();
        List<float[]> results = new ArrayList<>(texts.size());
        for (String text : texts) {
            results.add(embed(text));
        }
        long elapsed = System.currentTimeMillis() - apiStart;

        log.info("[PERF]     豆包 Embedding API批量调用（{}条逐条）: {}ms", texts.size(), elapsed);
        return results;
    }

    @Override
    public String getProviderName() {
        return "doubao";
    }

    @Override
    public int getDimension() {
        return DIMENSION;
    }

    private boolean isAvailable() {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    private String buildRequestBody(List<String> texts) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", config.getModel());
            root.put("dimensions", DIMENSION);

            ArrayNode input = root.putArray("input");
            for (String text : texts) {
                ObjectNode item = input.addObject();
                item.put("type", "text");
                item.put("text", text);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建Embedding请求JSON失败", e);
        }
    }

    private float[] parseSingleResponse(String responseBody) {
        JsonNode root = parseResponseBody(responseBody);
        JsonNode data = root.get("data");

        if (data == null || data.isNull()) {
            throw new RuntimeException("响应数据为空");
        }

        // multimodal端点返回对象 {"data": {"embedding": [...]}}，标准端点返回数组 {"data": [...]}
        JsonNode embeddingNode;
        if (data.isArray()) {
            JsonNode firstItem = data.get(0);
            if (firstItem == null) {
                throw new RuntimeException("响应数据为空");
            }
            embeddingNode = firstItem.get("embedding");
        } else {
            embeddingNode = data.get("embedding");
        }

        if (embeddingNode == null || !embeddingNode.isArray()) {
            throw new RuntimeException("嵌入向量为空");
        }

        return convertToFloatArray(embeddingNode);
    }

    private JsonNode parseResponseBody(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new RuntimeException("响应为空");
        }

        log.info("豆包 Embedding API响应: {}",
                responseBody.length() > 500 ? responseBody.substring(0, 500) + "..." : responseBody);

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.has("error")) {
                JsonNode error = root.get("error");
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                throw new RuntimeException("豆包 Embedding API错误: " + message);
            }

            return root;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("解析响应失败: " + e.getMessage());
        }
    }

    private void validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("输入文本不能为空");
        }
        int maxTokens = config.getMaxTokens() != null ? config.getMaxTokens() : 8192;
        if (text.length() > maxTokens) {
            throw new IllegalArgumentException("输入文本长度不能超过" + maxTokens + "字符");
        }
    }

    private float[] convertToFloatArray(JsonNode embeddingNode) {
        float[] embedding = new float[embeddingNode.size()];
        for (int i = 0; i < embeddingNode.size(); i++) {
            embedding[i] = (float) embeddingNode.get(i).asDouble();
        }
        return embedding;
    }
}
