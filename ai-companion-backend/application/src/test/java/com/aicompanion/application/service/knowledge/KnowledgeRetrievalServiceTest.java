package com.aicompanion.application.service.knowledge;

import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.infrastructure.mapper.KnowledgeMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * KnowledgeRetrievalService单元测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("KnowledgeRetrievalService单元测试")
class KnowledgeRetrievalServiceTest {

    @Mock
    private KnowledgeMapper knowledgeMapper;

    @Mock
    private EmbeddingService embeddingService;

    private KnowledgeRetrievalService retrievalService;

    @BeforeEach
    void setUp() {
        retrievalService = new KnowledgeRetrievalServiceImpl(knowledgeMapper, embeddingService);
        reset(knowledgeMapper, embeddingService);
    }

    // ========== 向量搜索测试 ==========

    @Test
    @DisplayName("searchByVector - 成功执行向量搜索")
    void testSearchByVector_Success() throws EmbeddingException {
        // Given
        String queryText = "如何缓解焦虑";
        int topK = 5;
        float[] mockEmbedding = new float[1536];
        String embeddingStr = "{" + String.join(",", Collections.nCopies(1536, "0.0")) + "}";

        when(embeddingService.embed(queryText)).thenReturn(mockEmbedding);
        when(knowledgeMapper.searchByVector(anyString(), eq(topK)))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.searchByVector(queryText, topK);

        // Then
        assertThat(results).hasSize(1);
        verify(embeddingService).embed(queryText);
        verify(knowledgeMapper).searchByVector(anyString(), eq(topK));
    }

    @Test
    @DisplayName("searchByVector - 嵌入生成失败抛出异常")
    void testSearchByVector_EmbeddingFailed() throws EmbeddingException {
        // Given
        String queryText = "测试查询";
        int topK = 5;

        when(embeddingService.embed(queryText))
            .thenThrow(EmbeddingException.apiError("嵌入生成失败"));

        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByVector(queryText, topK))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("生成向量嵌入失败");

        verify(embeddingService).embed(queryText);
        verify(knowledgeMapper, never()).searchByVector(anyString(), anyInt());
    }

    @Test
    @DisplayName("searchByVector - 空查询文本抛出异常")
    void testSearchByVector_EmptyQuery() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByVector("", 5))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("查询文本不能为空");
    }

    @Test
    @DisplayName("searchByVector - 无效topK抛出异常")
    void testSearchByVector_InvalidTopK() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByVector("测试", 0))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("topK必须大于0");

        assertThatThrownBy(() -> retrievalService.searchByVector("测试", 101))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("topK不能超过100");
    }

    // ========== 分类搜索测试 ==========

    @Test
    @DisplayName("searchByCategory - 成功按分类搜索")
    void testSearchByCategory_Success() {
        // Given
        String category = "psychology";
        int topK = 10;

        when(knowledgeMapper.searchByCategory(category, topK))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.searchByCategory(category, topK);

        // Then
        assertThat(results).hasSize(1);
        verify(knowledgeMapper).searchByCategory(category, topK);
    }

    @Test
    @DisplayName("searchByCategory - 空分类抛出异常")
    void testSearchByCategory_EmptyCategory() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByCategory("", 10))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("分类不能为空");
    }

    // ========== 标签搜索测试 ==========

    @Test
    @DisplayName("searchByTags - 成功按标签搜索")
    void testSearchByTags_Success() {
        // Given
        String[] tags = {"empathy", "communication"};
        int topK = 5;

        when(knowledgeMapper.searchByTags(tags, topK))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.searchByTags(tags, topK);

        // Then
        assertThat(results).hasSize(1);
        verify(knowledgeMapper).searchByTags(tags, topK);
    }

    @Test
    @DisplayName("searchByTags - 空标签数组抛出异常")
    void testSearchByTags_EmptyTags() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByTags(new String[]{}, 5))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("标签数组不能为空");
    }

    @Test
    @DisplayName("searchByTags - 包含空标签抛出异常")
    void testSearchByTags_ContainsEmptyTag() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByTags(new String[]{"empathy", ""}, 5))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("标签不能包含空字符串");
    }

    // ========== 混合搜索测试 ==========

    @Test
    @DisplayName("searchHybrid - 成功执行混合搜索")
    void testSearchHybrid_Success() throws EmbeddingException {
        // Given
        String queryText = "同理心倾听";
        String category = "psychology";
        int topK = 3;
        float[] mockEmbedding = new float[1536];

        when(embeddingService.embed(queryText)).thenReturn(mockEmbedding);
        when(knowledgeMapper.searchByVectorAndCategory(anyString(), eq(category), eq(topK)))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.searchHybrid(queryText, category, topK);

        // Then
        assertThat(results).hasSize(1);
        verify(embeddingService).embed(queryText);
        verify(knowledgeMapper).searchByVectorAndCategory(anyString(), eq(category), eq(topK));
    }

    @Test
    @DisplayName("searchHybrid - 嵌入生成失败抛出异常")
    void testSearchHybrid_EmbeddingFailed() throws EmbeddingException {
        // Given
        String queryText = "测试";
        String category = "psychology";
        int topK = 3;

        when(embeddingService.embed(queryText))
            .thenThrow(EmbeddingException.apiError("嵌入生成失败"));

        // When & Then
        assertThatThrownBy(() -> retrievalService.searchHybrid(queryText, category, topK))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("生成向量嵌入失败");
    }

    // ========== 关键词搜索测试 ==========

    @Test
    @DisplayName("searchByKeyword - 成功按关键词搜索")
    void testSearchByKeyword_Success() {
        // Given
        String keyword = "同理心";
        int topK = 10;

        when(knowledgeMapper.searchByKeyword(keyword, topK))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.searchByKeyword(keyword, topK);

        // Then
        assertThat(results).hasSize(1);
        verify(knowledgeMapper).searchByKeyword(keyword, topK);
    }

    @Test
    @DisplayName("searchByKeyword - 空关键词抛出异常")
    void testSearchByKeyword_EmptyKeyword() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.searchByKeyword("", 10))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("关键词不能为空");
    }

    // ========== Top-N查询测试 ==========

    @Test
    @DisplayName("getTopNByCategory - 成功获取Top-N知识")
    void testGetTopNByCategory_Success() {
        // Given
        String category = "psychology";
        int limit = 5;

        when(knowledgeMapper.selectTopNByCategory(category, limit))
            .thenReturn(Arrays.asList(createMockKnowledge()));

        // When
        List<Knowledge> results = retrievalService.getTopNByCategory(category, limit);

        // Then
        assertThat(results).hasSize(1);
        verify(knowledgeMapper).selectTopNByCategory(category, limit);
    }

    @Test
    @DisplayName("getTopNByCategory - 无效limit抛出异常")
    void testGetTopNByCategory_InvalidLimit() {
        // When & Then
        assertThatThrownBy(() -> retrievalService.getTopNByCategory("psychology", 0))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("limit必须大于0");

        assertThatThrownBy(() -> retrievalService.getTopNByCategory("psychology", 101))
            .isInstanceOf(KnowledgeRetrievalException.class)
            .hasMessageContaining("limit不能超过100");
    }

    // ========== 统计测试 ==========

    @Test
    @DisplayName("countByCategory - 成功统计分类数量")
    void testCountByCategory_Success() {
        // Given
        String category = "psychology";
        when(knowledgeMapper.countByCategory(category)).thenReturn(25);

        // When
        int count = retrievalService.countByCategory(category);

        // Then
        assertThat(count).isEqualTo(25);
        verify(knowledgeMapper).countByCategory(category);
    }

    @Test
    @DisplayName("countAll - 成功统计总数")
    void testCountAll_Success() {
        // Given
        when(knowledgeMapper.countAll()).thenReturn(60);

        // When
        int count = retrievalService.countAll();

        // Then
        assertThat(count).isEqualTo(60);
        verify(knowledgeMapper).countAll();
    }

    @Test
    @DisplayName("getAllCategories - 成功获取所有分类")
    void testGetAllCategories_Success() {
        // Given
        List<String> mockCategories = Arrays.asList("psychology", "philosophy", "bazi");
        when(knowledgeMapper.selectAllCategories()).thenReturn(mockCategories);

        // When
        List<String> categories = retrievalService.getAllCategories();

        // Then
        assertThat(categories).hasSize(3);
        assertThat(categories).containsExactly("psychology", "philosophy", "bazi");
        verify(knowledgeMapper).selectAllCategories();
    }

    // ========== 服务可用性测试 ==========

    @Test
    @DisplayName("isAvailable - 服务可用返回true")
    void testIsAvailable_True() {
        // Given
        when(embeddingService.isAvailable()).thenReturn(true);

        // When
        boolean available = retrievalService.isAvailable();

        // Then
        assertThat(available).isTrue();
    }

    @Test
    @DisplayName("isAvailable - 服务不可用返回false")
    void testIsAvailable_False() {
        // Given
        when(embeddingService.isAvailable()).thenReturn(false);

        // When
        boolean available = retrievalService.isAvailable();

        // Then
        assertThat(available).isFalse();
    }

    // ========== 辅助方法 ==========

    /**
     * 创建模拟的Knowledge对象
     */
    private Knowledge createMockKnowledge() {
        return Knowledge.builder()
            .id(1L)
            .category("psychology")
            .subcategory("emotional_support")
            .title("同理心倾听")
            .content("同理心倾听是一种重要的沟通技巧，需要全神贯注地理解对方的情感和观点。")
            .tags(new String[]{"empathy", "communication", "listening"})
            .reference("心理学导论")
            .createdAt(LocalDateTime.now())
            .build();
    }
}
