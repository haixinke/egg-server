package com.aicompanion.application.service.memory.retrieval;

import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.infrastructure.mapper.MemoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 记忆检索服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class MemoryRetrievalServiceImpl implements MemoryRetrievalService {

    private final MemoryMapper memoryMapper;
    private final EmbeddingService embeddingService;

    public MemoryRetrievalServiceImpl(MemoryMapper memoryMapper, EmbeddingService embeddingService) {
        this.memoryMapper = memoryMapper;
        this.embeddingService = embeddingService;
    }

    @Override
    public List<Memory> searchByVector(Long aiPetId, String queryText, int limit) throws MemoryRetrievalException {
        // Validate inputs
        validateQueryText(queryText);
        validateLimit(limit);

        try {
            // Generate embedding for query text
            long start = System.currentTimeMillis();
            float[] queryEmbedding = embeddingService.embed(queryText);
            log.info("[PERF]   记忆检索-Embedding: {}ms", System.currentTimeMillis() - start);

            // Convert to string format for pgvector
            String embeddingStr = floatArrayToString(queryEmbedding);

            // Search by vector similarity
            start = System.currentTimeMillis();
            List<Memory> memories = memoryMapper.vectorSearch(aiPetId, embeddingStr, limit);
            log.info("[PERF]   记忆检索-向量DB查询: {}ms, 返回{}条", System.currentTimeMillis() - start, memories.size());

            if (log.isDebugEnabled()) {
                log.debug("===== 向量搜索结果 ===== queryText={}, aiPetId={}, 返回{}个记忆", queryText, aiPetId, memories.size());
                for (int i = 0; i < memories.size(); i++) {
                    Memory m = memories.get(i);
                    log.debug("[记忆{}] id={}, type={}, subject={}, content={}, importance={}",
                            i, m.getId(), m.getMemoryType(), m.getSubject(), m.getContent(), m.getImportance());
                }
                log.debug("===== 向量搜索结果结束 =====");
            }

            return memories;

        } catch (EmbeddingException e) {
            log.error("向量嵌入生成失败", e);
            throw MemoryRetrievalException.embeddingFailed("查询文本向量嵌入失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("向量搜索失败", e);
            throw MemoryRetrievalException.searchFailed("向量搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Memory> searchByVectorWithThreshold(Long aiPetId, String queryText, int limit, double minSimilarity) throws MemoryRetrievalException {
        // Validate inputs
        validateQueryText(queryText);
        validateLimit(limit);
        validateSimilarity(minSimilarity);

        try {
            // Generate embedding for query text
            float[] queryEmbedding = embeddingService.embed(queryText);

            // Convert to string format for pgvector
            String embeddingStr = floatArrayToString(queryEmbedding);

            // Search with similarity threshold
            List<Memory> memories = memoryMapper.vectorSearchWithThreshold(aiPetId, embeddingStr, limit, minSimilarity);

            if (log.isDebugEnabled()) {
                log.debug("===== 向量搜索结果（阈值{}） ===== queryText={}, aiPetId={}, 返回{}个记忆", minSimilarity, queryText, aiPetId, memories.size());
                for (int i = 0; i < memories.size(); i++) {
                    Memory m = memories.get(i);
                    log.debug("[记忆{}] id={}, type={}, subject={}, content={}, importance={}",
                            i, m.getId(), m.getMemoryType(), m.getSubject(), m.getContent(), m.getImportance());
                }
                log.debug("===== 向量搜索结果结束 =====");
            }

            return memories;

        } catch (EmbeddingException e) {
            log.error("向量嵌入生成失败", e);
            throw MemoryRetrievalException.embeddingFailed("查询文本向量嵌入失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("向量搜索失败", e);
            throw MemoryRetrievalException.searchFailed("向量搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Memory> hybridSearch(Long aiPetId, String queryText, int limit) throws MemoryRetrievalException {
        // 短查询（≤5字）走混合检索：向量 + 关键词，取并集
        if (queryText.length() <= 5) {
            return hybridSearchWithKeyword(aiPetId, queryText, limit);
        }
        // 长查询直接走向量搜索（带阈值）
        return searchByVectorWithThreshold(aiPetId, queryText, limit, 0.7);
    }

    /**
     * 混合搜索：向量相似度 + 关键词匹配，取并集去重
     * 向量结果排前面（更相关），关键词结果补充在后面
     */
    private List<Memory> hybridSearchWithKeyword(Long aiPetId, String queryText, int limit) throws MemoryRetrievalException {
        List<Memory> vectorResults = List.of();
        List<Memory> keywordResults = List.of();

        try {
            // 向量搜索（降低阈值到0.5，短查询相似度普遍偏低）
            vectorResults = searchByVectorWithThreshold(aiPetId, queryText, limit, 0.5);
        } catch (MemoryRetrievalException e) {
            log.warn("混合搜索-向量部分失败，降级为关键词搜索: {}", e.getMessage());
        }

        try {
            keywordResults = memoryMapper.searchByKeyword(aiPetId, queryText, limit);
        } catch (Exception e) {
            log.warn("混合搜索-关键词部分失败: {}", e.getMessage());
        }

        // 合并去重：向量结果优先
        Map<Long, Memory> merged = vectorResults.stream()
                .collect(Collectors.toMap(Memory::getId, Function.identity(), (a, b) -> a));

        for (Memory m : keywordResults) {
            merged.putIfAbsent(m.getId(), m);
        }

        return List.copyOf(merged.values());
    }

    @Override
    public List<Memory> searchByPrecomputedVector(Long aiPetId, String precomputedEmbedding, int limit) throws MemoryRetrievalException {
        validateLimit(limit);
        if (precomputedEmbedding == null || precomputedEmbedding.isBlank()) {
            throw MemoryRetrievalException.invalidQuery("预计算向量不能为空");
        }

        try {
            long start = System.currentTimeMillis();
            List<Memory> memories = memoryMapper.vectorSearch(aiPetId, precomputedEmbedding, limit);
            log.info("[PERF]   记忆检索-预计算向量DB查询: {}ms, 返回{}条", System.currentTimeMillis() - start, memories.size());
            return memories;
        } catch (Exception e) {
            log.error("预计算向量搜索失败", e);
            throw MemoryRetrievalException.searchFailed("预计算向量搜索失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Memory> getTopMemories(Long aiPetId, int limit) throws MemoryRetrievalException {
        validateLimit(limit);

        if (limit == 0) {
            return List.of();
        }

        try {
            List<Memory> memories = memoryMapper.selectTopNByImportance(aiPetId, limit);

            log.debug("获取Top-{}记忆", memories.size());

            return memories;

        } catch (Exception e) {
            log.error("获取重要记忆失败", e);
            throw MemoryRetrievalException.searchFailed("获取重要记忆失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Memory> getRecentMemories(Long aiPetId, int days) throws MemoryRetrievalException {
        validateDays(days);

        if (days == 0) {
            return List.of();
        }

        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(days);
            List<Memory> memories = memoryMapper.selectRecentMemories(aiPetId, cutoffDate);

            log.debug("获取最近{}天的{}个记忆", days, memories.size());

            return memories;

        } catch (Exception e) {
            log.error("获取最近记忆失败", e);
            throw MemoryRetrievalException.searchFailed("获取最近记忆失败: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isAvailable() {
        return embeddingService != null && embeddingService.isAvailable();
    }

    // ========== Private Validation Methods ==========

    private void validateQueryText(String queryText) throws MemoryRetrievalException {
        if (queryText == null || queryText.isBlank()) {
            throw MemoryRetrievalException.invalidQuery("查询文本不能为空");
        }
    }

    private void validateLimit(int limit) throws MemoryRetrievalException {
        if (limit < 0) {
            throw MemoryRetrievalException.invalidQuery("返回数量限制不能为负数");
        }
    }

    private void validateSimilarity(double similarity) throws MemoryRetrievalException {
        if (similarity < 0.0 || similarity > 1.0) {
            throw MemoryRetrievalException.invalidQuery("相似度阈值必须在0-1之间");
        }
    }

    private void validateDays(int days) throws MemoryRetrievalException {
        if (days < 0) {
            throw MemoryRetrievalException.invalidQuery("天数不能为负数");
        }
    }

    // ========== Helper Methods ==========

    /**
     * Convert float array to string format for pgvector
     * Format: "[0.1,0.2,0.3,...]"
     *
     * @param array float array
     * @return string representation
     */
    private String floatArrayToString(float[] array) {
        if (array == null || array.length == 0) {
            return "[]";
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(",");
            }
        }
        sb.append("]");

        return sb.toString();
    }
}
