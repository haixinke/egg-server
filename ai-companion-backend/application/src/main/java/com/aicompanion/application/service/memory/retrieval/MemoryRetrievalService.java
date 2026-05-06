package com.aicompanion.application.service.memory.retrieval;

import com.aicompanion.domain.entity.Memory;

import java.util.List;

/**
 * 记忆检索服务接口
 *
 * 负责从记忆库中检索相关记忆，支持多种检索方式
 *
 * @author AI Companion Team
 */
public interface MemoryRetrievalService {

    /**
     * 向量相似度搜索
     *
     * @param aiPetId AI宠物ID
     * @param queryText 查询文本（会被转换为向量）
     * @param limit 返回数量限制
     * @return 按相似度降序排列的记忆列表
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> searchByVector(Long aiPetId, String queryText, int limit) throws MemoryRetrievalException;

    /**
     * 使用预计算的向量进行相似度搜索（跳过embedding计算）
     *
     * @param aiPetId AI宠物ID
     * @param precomputedEmbedding pgvector格式的向量字符串，如 "[0.1,0.2,...]"
     * @param limit 返回数量限制
     * @return 按相似度降序排列的记忆列表
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> searchByPrecomputedVector(Long aiPetId, String precomputedEmbedding, int limit) throws MemoryRetrievalException;

    /**
     * 向量相似度搜索（带阈值过滤）
     *
     * @param aiPetId AI宠物ID
     * @param queryText 查询文本
     * @param limit 返回数量限制
     * @param minSimilarity 最小相似度阈值（0-1）
     * @return 按相似度降序排列的记忆列表，只返回相似度>=阈值的记忆
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> searchByVectorWithThreshold(Long aiPetId, String queryText, int limit, double minSimilarity) throws MemoryRetrievalException;

    /**
     * 混合搜索（向量+关键词）
     *
     * @param aiPetId AI宠物ID
     * @param queryText 查询文本
     * @param limit 返回数量限制
     * @return 按综合评分降序排列的记忆列表
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> hybridSearch(Long aiPetId, String queryText, int limit) throws MemoryRetrievalException;

    /**
     * 获取重要记忆（Top-N）
     *
     * @param aiPetId AI宠物ID
     * @param limit 返回数量限制
     * @return 按重要性降序排列的记忆列表
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> getTopMemories(Long aiPetId, int limit) throws MemoryRetrievalException;

    /**
     * 获取最近记忆
     *
     * @param aiPetId AI宠物ID
     * @param days 天数（最近N天）
     * @return 按时间倒序排列的记忆列表
     * @throws MemoryRetrievalException 检索失败时抛出
     */
    List<Memory> getRecentMemories(Long aiPetId, int days) throws MemoryRetrievalException;

    /**
     * 检查服务是否可用
     *
     * @return true如果服务可用，false如果不可用
     */
    boolean isAvailable();
}
