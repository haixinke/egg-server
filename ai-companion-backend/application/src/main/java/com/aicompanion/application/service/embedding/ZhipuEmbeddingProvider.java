package com.aicompanion.application.service.embedding;

import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.embedding.EmbeddingCreateParams;
import ai.z.openapi.service.embedding.EmbeddingResponse;
import ai.z.openapi.service.embedding.Embedding;
import ai.z.openapi.service.model.ChatError;
import com.aicompanion.infrastructure.config.EmbeddingProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 智谱AI Embedding Provider实现
 *
 * 对接智谱AI Embedding API（embedding-3模型）
 * 使用官方SDK，生成1024维向量嵌入
 *
 * API文档：https://open.bigmodel.cn/dev/api#embedding
 *
 * @author AI Companion Team
 */
@Slf4j
public class ZhipuEmbeddingProvider implements EmbeddingProvider {

    private final ZhipuAiClient client;
    private final EmbeddingProperties.EmbeddingProviderConfig config;

    /**
     * 向量维度（embedding-3模型支持自定义维度，这里指定1024以匹配pgvector列）
     */
    private static final int DIMENSION = 1024;

    public ZhipuEmbeddingProvider(EmbeddingProperties.EmbeddingProviderConfig config,
                                   WebClient.Builder webClientBuilder) {
        this.config = config;
        this.client = createClient();
        log.info("智谱AI Embedding Provider创建成功，model={}", config.getModel());
    }

    @Override
    public float[] embed(String text) {
        validateText(text);

        EmbeddingCreateParams request = EmbeddingCreateParams.builder()
                .model(config.getModel())
                .input(text)
                .dimensions(DIMENSION)
                .build();

        log.info("调用智谱AI Embedding API: model={}, dimensions={}", config.getModel(), DIMENSION);

        EmbeddingResponse response = client.embeddings().createEmbeddings(request);
        validateResponse(response);

        List<Double> embeddingList = response.getData().getData().get(0).getEmbedding();
        log.info("智谱AI Embedding API调用成功: dimension={}", embeddingList.size());

        return convertToFloatArray(embeddingList);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("文本列表不能为空");
        }

        validateText(texts.get(0));

        EmbeddingCreateParams request = EmbeddingCreateParams.builder()
                .model(config.getModel())
                .input(texts)
                .dimensions(DIMENSION)
                .build();

        log.info("调用智谱AI Embedding API（批量）: model={}, count={}, dimensions={}",
                config.getModel(), texts.size(), DIMENSION);

        EmbeddingResponse response = client.embeddings().createEmbeddings(request);
        validateResponse(response);

        List<Embedding> dataList = response.getData().getData();
        if (dataList.size() != texts.size()) {
            throw new RuntimeException(
                    String.format("返回的嵌入数量(%d)与请求数量(%d)不匹配", dataList.size(), texts.size())
            );
        }

        List<float[]> embeddings = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i++) {
            embeddings.add(convertToFloatArray(dataList.get(i).getEmbedding()));
        }

        log.info("智谱AI Embedding API批量调用成功: count={}", texts.size());
        return embeddings;
    }

    @Override
    public String getProviderName() {
        return "zhipu";
    }

    @Override
    public int getDimension() {
        return DIMENSION;
    }

    private ZhipuAiClient createClient() {
        return ZhipuAiClient.builder()
                .ofZHIPU()
                .apiKey(config.getApiKey())
                .build();
    }

    private void validateResponse(EmbeddingResponse response) {
        if (response == null) {
            throw new RuntimeException("响应为空");
        }

        if (!response.isSuccess()) {
            String errorMsg = response.getMsg();
            ChatError error = response.getError();
            if (error != null) {
                log.error("智谱AI Embedding API返回错误: code={}, message={}", error.getCode(), error.getMessage());
                throw new RuntimeException("API错误: " + error.getMessage());
            }
            throw new RuntimeException("API调用失败: " + errorMsg);
        }

        var data = response.getData();
        if (data == null || data.getData() == null || data.getData().isEmpty()) {
            throw new RuntimeException("响应数据为空");
        }

        for (Embedding item : data.getData()) {
            if (item.getEmbedding() == null || item.getEmbedding().isEmpty()) {
                throw new RuntimeException("嵌入向量为空");
            }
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

    private float[] convertToFloatArray(List<Double> embeddingList) {
        float[] embedding = new float[embeddingList.size()];
        for (int i = 0; i < embeddingList.size(); i++) {
            embedding[i] = embeddingList.get(i).floatValue();
        }
        return embedding;
    }
}
