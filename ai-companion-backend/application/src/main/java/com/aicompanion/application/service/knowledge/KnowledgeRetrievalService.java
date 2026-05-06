package com.aicompanion.application.service.knowledge;

import com.aicompanion.domain.entity.Knowledge;

import java.util.List;

/**
 * 知识检索服务接口
 *
 * 负责从知识库中检索相关知识，支持向量搜索、分类过滤、标签匹配等多种检索方式
 *
 * @author AI Companion Team
 */
public interface KnowledgeRetrievalService {

    /**
     * 向量相似度搜索
     *
     * @param queryText 查询文本（会被转换为向量）
     * @param topK 返回数量限制
     * @return 按相似度降序排列的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchByVector(String queryText, int topK) throws KnowledgeRetrievalException;

    /**
     * 使用预计算的向量进行相似度搜索（跳过embedding计算）
     *
     * @param precomputedEmbedding pgvector格式的向量字符串，如 "[0.1,0.2,...]"
     * @param topK 返回数量限制
     * @return 按相似度降序排列的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchByPrecomputedVector(String precomputedEmbedding, int topK) throws KnowledgeRetrievalException;

    /**
     * 按分类搜索知识
     *
     * @param category 知识分类（psychology/philosophy/bazi）
     * @param topK 返回数量限制
     * @return 指定分类的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchByCategory(String category, int topK) throws KnowledgeRetrievalException;

    /**
     * 按标签搜索知识（匹配任意标签）
     *
     * @param tags 标签数组
     * @param topK 返回数量限制
     * @return 匹配任意标签的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchByTags(String[] tags, int topK) throws KnowledgeRetrievalException;

    /**
     * 混合搜索（向量+分类过滤）
     *
     * 先通过向量搜索找到语义相关的知识，再按分类过滤
     *
     * @param queryText 查询文本
     * @param category 知识分类
     * @param topK 返回数量限制
     * @return 按相似度降序排列的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchHybrid(String queryText, String category, int topK) throws KnowledgeRetrievalException;

    /**
     * 关键词搜索（匹配标题和内容）
     *
     * @param keyword 关键词
     * @param topK 返回数量限制
     * @return 匹配关键词的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> searchByKeyword(String keyword, int topK) throws KnowledgeRetrievalException;

    /**
     * 获取所有知识分类
     *
     * @return 分类列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<String> getAllCategories() throws KnowledgeRetrievalException;

    /**
     * 统计指定分类的知识数量
     *
     * @param category 知识分类
     * @return 知识数量
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    int countByCategory(String category) throws KnowledgeRetrievalException;

    /**
     * 统计知识总数
     *
     * @return 知识总数
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    int countAll() throws KnowledgeRetrievalException;

    /**
     * 获取指定分类的Top-N知识
     *
     * @param category 知识分类
     * @param limit 返回数量限制
     * @return 按创建时间倒序排列的知识列表
     * @throws KnowledgeRetrievalException 检索失败时抛出
     */
    List<Knowledge> getTopNByCategory(String category, int limit) throws KnowledgeRetrievalException;

    /**
     * 检查服务是否可用
     *
     * @return true如果服务可用，false如果服务不可用
     */
    boolean isAvailable();
}
