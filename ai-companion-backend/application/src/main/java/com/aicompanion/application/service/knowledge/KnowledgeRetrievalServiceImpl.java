package com.aicompanion.application.service.knowledge;

import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.infrastructure.mapper.KnowledgeMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 知识检索服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class KnowledgeRetrievalServiceImpl implements KnowledgeRetrievalService {

    private final KnowledgeMapper knowledgeMapper;
    private final EmbeddingService embeddingService;

    public KnowledgeRetrievalServiceImpl(KnowledgeMapper knowledgeMapper, EmbeddingService embeddingService) {
        this.knowledgeMapper = knowledgeMapper;
        this.embeddingService = embeddingService;
    }

    @Override
    public List<Knowledge> searchByVector(String queryText, int topK) throws KnowledgeRetrievalException {
        // Validate inputs
        validateQueryText(queryText);
        validateTopK(topK);

        try {
            log.debug("执行向量搜索: query={}, topK={}", queryText, topK);

            // Generate embedding for query text
            long start = System.currentTimeMillis();
            float[] embedding = embeddingService.embed(queryText);
            log.info("[PERF]   知识检索-Embedding: {}ms", System.currentTimeMillis() - start);

            String embeddingStr = arrayToPostgresVector(embedding);

            // Perform vector search
            start = System.currentTimeMillis();
            List<Knowledge> results = knowledgeMapper.searchByVector(embeddingStr, topK);
            log.info("[PERF]   知识检索-向量DB查询: {}ms, 返回{}条", System.currentTimeMillis() - start, results.size());

            if (log.isDebugEnabled()) {
                log.debug("===== 知识库向量搜索结果 ===== query={}, 返回{}个知识", queryText, results.size());
                for (int i = 0; i < results.size(); i++) {
                    Knowledge k = results.get(i);
                    log.debug("[知识{}] id={}, category={}, title=\n{}", i, k.getId(), k.getCategory(), k.getContent());
                }
                log.debug("===== 知识库向量搜索结果结束 =====");
            }
            return results;

        } catch (EmbeddingException e) {
            log.error("生成向量嵌入失败: {}", e.getMessage(), e);
            throw KnowledgeRetrievalException.searchFailed("生成向量嵌入失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("向量搜索失败", e);
            throw KnowledgeRetrievalException.searchFailed("向量搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> searchByPrecomputedVector(String precomputedEmbedding, int topK) throws KnowledgeRetrievalException {
        validateTopK(topK);
        if (precomputedEmbedding == null || precomputedEmbedding.isBlank()) {
            throw KnowledgeRetrievalException.invalidParameter("预计算向量不能为空");
        }

        try {
            long start = System.currentTimeMillis();
            List<Knowledge> results = knowledgeMapper.searchByVector(precomputedEmbedding, topK);
            log.info("[PERF]   知识检索-预计算向量DB查询: {}ms, 返回{}条", System.currentTimeMillis() - start, results.size());
            return results;
        } catch (Exception e) {
            log.error("预计算向量搜索失败", e);
            throw KnowledgeRetrievalException.searchFailed("预计算向量搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> searchByCategory(String category, int topK) throws KnowledgeRetrievalException {
        // Validate inputs
        validateCategory(category);
        validateTopK(topK);

        try {
            log.debug("执行分类搜索: category={}, topK={}", category, topK);

            // Perform category search
            List<Knowledge> results = knowledgeMapper.searchByCategory(category, topK);

            log.debug("分类搜索返回{}个知识", results.size());
            return results;

        } catch (Exception e) {
            log.error("分类搜索失败: category={}", category, e);
            throw KnowledgeRetrievalException.searchFailed("分类搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> searchByTags(String[] tags, int topK) throws KnowledgeRetrievalException {
        // Validate inputs
        validateTags(tags);
        validateTopK(topK);

        try {
            log.debug("执行标签搜索: tags={}, topK={}", Arrays.toString(tags), topK);

            // Perform tag search
            List<Knowledge> results = knowledgeMapper.searchByTags(tags, topK);

            log.debug("标签搜索返回{}个知识", results.size());
            return results;

        } catch (Exception e) {
            log.error("标签搜索失败: tags={}", Arrays.toString(tags), e);
            throw KnowledgeRetrievalException.searchFailed("标签搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> searchHybrid(String queryText, String category, int topK) throws KnowledgeRetrievalException {
        // Validate inputs
        validateQueryText(queryText);
        validateCategory(category);
        validateTopK(topK);

        try {
            log.debug("执行混合搜索: query={}, category={}, topK={}", queryText, category, topK);

            // Generate embedding for query text
            float[] embedding = embeddingService.embed(queryText);
            String embeddingStr = arrayToPostgresVector(embedding);

            // Perform hybrid search (vector + category)
            List<Knowledge> results = knowledgeMapper.searchByVectorAndCategory(embeddingStr, category, topK);

            log.debug("混合搜索返回{}个知识", results.size());
            return results;

        } catch (EmbeddingException e) {
            log.error("生成向量嵌入失败: {}", e.getMessage(), e);
            throw KnowledgeRetrievalException.searchFailed("生成向量嵌入失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("混合搜索失败", e);
            throw KnowledgeRetrievalException.searchFailed("混合搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> searchByKeyword(String keyword, int topK) throws KnowledgeRetrievalException {
        // Validate inputs
        validateKeyword(keyword);
        validateTopK(topK);

        try {
            log.debug("执行关键词搜索: keyword={}, topK={}", keyword, topK);

            // Perform keyword search
            List<Knowledge> results = knowledgeMapper.searchByKeyword(keyword, topK);

            log.debug("关键词搜索返回{}个知识", results.size());
            return results;

        } catch (Exception e) {
            log.error("关键词搜索失败: keyword={}", keyword, e);
            throw KnowledgeRetrievalException.searchFailed("关键词搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Knowledge> getTopNByCategory(String category, int limit) throws KnowledgeRetrievalException {
        // Validate inputs
        validateCategory(category);
        validateLimit(limit);

        try {
            log.debug("获取Top-N知识: category={}, limit={}", category, limit);

            List<Knowledge> results = knowledgeMapper.selectTopNByCategory(category, limit);

            log.debug("返回{}个知识", results.size());
            return results;

        } catch (Exception e) {
            log.error("获取Top-N知识失败: category={}", category, e);
            throw KnowledgeRetrievalException.searchFailed("获取Top-N知识失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> getAllCategories() throws KnowledgeRetrievalException {
        try {
            log.debug("获取所有分类");

            List<String> categories = knowledgeMapper.selectAllCategories();

            log.debug("返回{}个分类", categories.size());
            return categories;

        } catch (Exception e) {
            log.error("获取所有分类失败", e);
            throw KnowledgeRetrievalException.searchFailed("获取所有分类失败: " + e.getMessage(), e);
        }
    }

    @Override
    public int countByCategory(String category) throws KnowledgeRetrievalException {
        // Validate inputs
        validateCategory(category);

        try {
            int count = knowledgeMapper.countByCategory(category);
            log.debug("分类{}的知识数量: {}", category, count);
            return count;

        } catch (Exception e) {
            log.error("统计分类知识数量失败: category={}", category, e);
            throw KnowledgeRetrievalException.searchFailed("统计分类知识数量失败: " + e.getMessage(), e);
        }
    }

    @Override
    public int countAll() throws KnowledgeRetrievalException {
        try {
            int count = knowledgeMapper.countAll();
            log.debug("知识总数: {}", count);
            return count;

        } catch (Exception e) {
            log.error("统计知识总数失败", e);
            throw KnowledgeRetrievalException.searchFailed("统计知识总数失败: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isAvailable() {
        return knowledgeMapper != null && embeddingService != null && embeddingService.isAvailable();
    }

    // ========== 私有辅助方法 ==========

    /**
     * 验证查询文本
     */
    private void validateQueryText(String queryText) {
        if (queryText == null || queryText.trim().isEmpty()) {
            throw KnowledgeRetrievalException.invalidParameter("查询文本不能为空");
        }
    }

    /**
     * 验证分类
     */
    private void validateCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw KnowledgeRetrievalException.invalidParameter("分类不能为空");
        }
    }

    /**
     * 验证标签数组
     */
    private void validateTags(String[] tags) {
        if (tags == null || tags.length == 0) {
            throw KnowledgeRetrievalException.invalidParameter("标签数组不能为空");
        }
        // 过滤空标签
        long emptyCount = Arrays.stream(tags).filter(String::isEmpty).count();
        if (emptyCount > 0) {
            throw KnowledgeRetrievalException.invalidParameter("标签不能包含空字符串");
        }
    }

    /**
     * 验证关键词
     */
    private void validateKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            throw KnowledgeRetrievalException.invalidParameter("关键词不能为空");
        }
    }

    /**
     * 验证topK参数
     */
    private void validateTopK(int topK) {
        if (topK <= 0) {
            throw KnowledgeRetrievalException.invalidParameter("topK必须大于0");
        }
        if (topK > 100) {
            throw KnowledgeRetrievalException.invalidParameter("topK不能超过100");
        }
    }

    /**
     * 验证limit参数
     */
    private void validateLimit(int limit) {
        if (limit <= 0) {
            throw KnowledgeRetrievalException.invalidParameter("limit必须大于0");
        }
        if (limit > 100) {
            throw KnowledgeRetrievalException.invalidParameter("limit不能超过100");
        }
    }

    /**
     * 将float数组转换为pgvector格式字符串
     *
     * 例如：[0.1, 0.2, 0.3] -> "[0.1,0.2,0.3]"
     */
    private String arrayToPostgresVector(float[] array) {
        if (array == null || array.length == 0) {
            return "[]";
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(array[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
