package com.aicompanion.application.service.embedding;

import java.util.List;

/**
 * Embedding Provider接口
 */
public interface EmbeddingProvider {

    /**
     * 获取文本的向量表示
     */
    float[] embed(String text);

    /**
     * 批量获取文本的向量表示
     */
    List<float[]> embedBatch(List<String> texts);

    /**
     * 获取供应商名称
     */
    String getProviderName();

    /**
     * 获取向量维度
     */
    int getDimension();
}
