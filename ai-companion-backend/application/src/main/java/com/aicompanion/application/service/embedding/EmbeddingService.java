package com.aicompanion.application.service.embedding;

/**
 * 向量嵌入服务接口
 *
 * 负责将文本转换为向量嵌入，用于语义搜索和相似度计算
 *
 * @author AI Companion Team
 */
public interface EmbeddingService {

    /**
     * 为单个文本生成向量嵌入
     *
     * @param text 输入文本
     * @return 1024维向量（float数组）
     * @throws EmbeddingException 嵌入生成失败时抛出
     */
    float[] embed(String text) throws EmbeddingException;

    /**
     * 为多个文本批量生成向量嵌入
     *
     * @param texts 输入文本列表
     * @return 向量列表，与输入文本顺序一致
     * @throws EmbeddingException 嵌入生成失败时抛出
     */
    float[][] embedBatch(String[] texts) throws EmbeddingException;

    /**
     * 获取向量维度
     *
     * @return 向量维度（例如：1024）
     */
    int getDimension();

    /**
     * 检查服务是否可用
     *
     * @return true如果服务可用，false如果服务不可用
     */
    boolean isAvailable();
}
