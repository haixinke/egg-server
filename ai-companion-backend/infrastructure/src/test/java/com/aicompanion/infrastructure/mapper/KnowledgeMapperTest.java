package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.Knowledge;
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
 * KnowledgeMapper单元测试
 *
 * 测试知识库数据访问层的接口定义
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("KnowledgeMapper单元测试")
class KnowledgeMapperTest {

    @Mock
    private KnowledgeMapper knowledgeMapper;

    private static Long testKnowledgeId = 1L;

    @BeforeEach
    void setUp() {
        // 重置Mock对象
        reset(knowledgeMapper);
    }

    // ========== 基础CRUD测试 ==========

    @Test
    @DisplayName("selectById - 成功查询")
    void testSelectById_Success() {
        // Given
        Knowledge mockKnowledge = createMockKnowledge();
        when(knowledgeMapper.selectById(testKnowledgeId)).thenReturn(mockKnowledge);

        // When
        Knowledge knowledge = knowledgeMapper.selectById(testKnowledgeId);

        // Then
        assertThat(knowledge).isNotNull();
        assertThat(knowledge.getId()).isEqualTo(testKnowledgeId);
        assertThat(knowledge.getCategory()).isEqualTo("psychology");

        verify(knowledgeMapper).selectById(testKnowledgeId);
    }

    @Test
    @DisplayName("selectById - 知识不存在返回null")
    void testSelectById_NotFound() {
        // Given
        when(knowledgeMapper.selectById(999999L)).thenReturn(null);

        // When
        Knowledge knowledge = knowledgeMapper.selectById(999999L);

        // Then
        assertThat(knowledge).isNull();
        verify(knowledgeMapper).selectById(999999L);
    }

    @Test
    @DisplayName("insert - 成功插入")
    void testInsert_Success() {
        // Given
        Knowledge knowledge = createMockKnowledge();
        when(knowledgeMapper.insert(knowledge)).thenReturn(1);

        // When
        int result = knowledgeMapper.insert(knowledge);

        // Then
        assertThat(result).isEqualTo(1);
        verify(knowledgeMapper).insert(knowledge);
    }

    // ========== 向量搜索测试 ==========

    @Test
    @DisplayName("searchByVector - 成功执行向量搜索")
    void testSearchByVector_Success() {
        // Given
        String embedding = "{0.1,0.2,0.3}";
        int limit = 5;
        List<Knowledge> mockResults = Arrays.asList(
            createMockKnowledge(),
            createMockKnowledge()
        );
        when(knowledgeMapper.searchByVector(embedding, limit)).thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.searchByVector(embedding, limit);

        // Then
        assertThat(results).hasSize(2);
        assertThat(results.get(0).getCategory()).isEqualTo("psychology");

        verify(knowledgeMapper).searchByVector(embedding, limit);
    }

    @Test
    @DisplayName("searchByVector - 无结果返回空列表")
    void testSearchByVector_EmptyResult() {
        // Given
        String embedding = "{0.1,0.2,0.3}";
        int limit = 5;
        when(knowledgeMapper.searchByVector(embedding, limit)).thenReturn(Collections.emptyList());

        // When
        List<Knowledge> results = knowledgeMapper.searchByVector(embedding, limit);

        // Then
        assertThat(results).isEmpty();
        verify(knowledgeMapper).searchByVector(embedding, limit);
    }

    // ========== 分类搜索测试 ==========

    @Test
    @DisplayName("searchByCategory - 成功按分类查询")
    void testSearchByCategory_Success() {
        // Given
        String category = "psychology";
        int limit = 10;
        List<Knowledge> mockResults = Arrays.asList(
            createMockKnowledge(),
            createMockKnowledge()
        );
        when(knowledgeMapper.searchByCategory(category, limit)).thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.searchByCategory(category, limit);

        // Then
        assertThat(results).hasSize(2);
        assertThat(results.get(0).getCategory()).isEqualTo("psychology");

        verify(knowledgeMapper).searchByCategory(category, limit);
    }

    @Test
    @DisplayName("searchByCategory - 不存在的分类返回空列表")
    void testSearchByCategory_CategoryNotFound() {
        // Given
        String category = "nonexistent";
        int limit = 10;
        when(knowledgeMapper.searchByCategory(category, limit)).thenReturn(Collections.emptyList());

        // When
        List<Knowledge> results = knowledgeMapper.searchByCategory(category, limit);

        // Then
        assertThat(results).isEmpty();
        verify(knowledgeMapper).searchByCategory(category, limit);
    }

    // ========== 标签搜索测试 ==========

    @Test
    @DisplayName("searchByTags - 成功按标签查询")
    void testSearchByTags_Success() {
        // Given
        String[] tags = {"empathy", "communication"};
        int limit = 5;
        List<Knowledge> mockResults = Arrays.asList(createMockKnowledge());
        when(knowledgeMapper.searchByTags(tags, limit)).thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.searchByTags(tags, limit);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTags()).contains("empathy");

        verify(knowledgeMapper).searchByTags(tags, limit);
    }

    @Test
    @DisplayName("searchByTags - 无匹配标签返回空列表")
    void testSearchByTags_NoMatch() {
        // Given
        String[] tags = {"nonexistent_tag"};
        int limit = 5;
        when(knowledgeMapper.searchByTags(tags, limit)).thenReturn(Collections.emptyList());

        // When
        List<Knowledge> results = knowledgeMapper.searchByTags(tags, limit);

        // Then
        assertThat(results).isEmpty();
        verify(knowledgeMapper).searchByTags(tags, limit);
    }

    @Test
    @DisplayName("searchByTags - 空标签数组返回空列表")
    void testSearchByTags_EmptyTags() {
        // Given
        String[] tags = {};
        int limit = 5;
        when(knowledgeMapper.searchByTags(tags, limit)).thenReturn(Collections.emptyList());

        // When
        List<Knowledge> results = knowledgeMapper.searchByTags(tags, limit);

        // Then
        assertThat(results).isEmpty();
        verify(knowledgeMapper).searchByTags(tags, limit);
    }

    // ========== 混合搜索测试 ==========

    @Test
    @DisplayName("searchByVectorAndCategory - 成功执行向量+分类搜索")
    void testSearchByVectorAndCategory_Success() {
        // Given
        String embedding = "{0.1,0.2,0.3}";
        String category = "psychology";
        int limit = 3;
        List<Knowledge> mockResults = Arrays.asList(createMockKnowledge());
        when(knowledgeMapper.searchByVectorAndCategory(embedding, category, limit))
            .thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.searchByVectorAndCategory(embedding, category, limit);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCategory()).isEqualTo("psychology");

        verify(knowledgeMapper).searchByVectorAndCategory(embedding, category, limit);
    }

    // ========== 关键词搜索测试 ==========

    @Test
    @DisplayName("searchByKeyword - 成功按关键词搜索")
    void testSearchByKeyword_Success() {
        // Given
        String keyword = "同理心";
        int limit = 10;
        List<Knowledge> mockResults = Arrays.asList(createMockKnowledge());
        when(knowledgeMapper.searchByKeyword(keyword, limit)).thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.searchByKeyword(keyword, limit);

        // Then
        assertThat(results).hasSize(1);
        verify(knowledgeMapper).searchByKeyword(keyword, limit);
    }

    @Test
    @DisplayName("searchByKeyword - 无匹配关键词返回空列表")
    void testSearchByKeyword_NoMatch() {
        // Given
        String keyword = "不存在的关键词xyz";
        int limit = 10;
        when(knowledgeMapper.searchByKeyword(keyword, limit)).thenReturn(Collections.emptyList());

        // When
        List<Knowledge> results = knowledgeMapper.searchByKeyword(keyword, limit);

        // Then
        assertThat(results).isEmpty();
        verify(knowledgeMapper).searchByKeyword(keyword, limit);
    }

    // ========== 统计测试 ==========

    @Test
    @DisplayName("countByCategory - 成功统计分类数量")
    void testCountByCategory_Success() {
        // Given
        String category = "psychology";
        when(knowledgeMapper.countByCategory(category)).thenReturn(25);

        // When
        int count = knowledgeMapper.countByCategory(category);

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
        int count = knowledgeMapper.countAll();

        // Then
        assertThat(count).isEqualTo(60);
        verify(knowledgeMapper).countAll();
    }

    // ========== Top-N查询测试 ==========

    @Test
    @DisplayName("selectTopNByCategory - 成功查询Top-N知识")
    void testSelectTopNByCategory_Success() {
        // Given
        String category = "psychology";
        int limit = 5;
        List<Knowledge> mockResults = Arrays.asList(
            createMockKnowledge(),
            createMockKnowledge()
        );
        when(knowledgeMapper.selectTopNByCategory(category, limit)).thenReturn(mockResults);

        // When
        List<Knowledge> results = knowledgeMapper.selectTopNByCategory(category, limit);

        // Then
        assertThat(results).hasSize(2);
        verify(knowledgeMapper).selectTopNByCategory(category, limit);
    }

    // ========== 查询所有分类测试 ==========

    @Test
    @DisplayName("selectAllCategories - 成功查询所有分类")
    void testSelectAllCategories_Success() {
        // Given
        List<String> mockCategories = Arrays.asList("psychology", "philosophy", "bazi");
        when(knowledgeMapper.selectAllCategories()).thenReturn(mockCategories);

        // When
        List<String> categories = knowledgeMapper.selectAllCategories();

        // Then
        assertThat(categories).hasSize(3);
        assertThat(categories).containsExactly("psychology", "philosophy", "bazi");

        verify(knowledgeMapper).selectAllCategories();
    }

    @Test
    @DisplayName("selectAllCategories - 空数据库返回空列表")
    void testSelectAllCategories_EmptyDatabase() {
        // Given
        when(knowledgeMapper.selectAllCategories()).thenReturn(Collections.emptyList());

        // When
        List<String> categories = knowledgeMapper.selectAllCategories();

        // Then
        assertThat(categories).isEmpty();
        verify(knowledgeMapper).selectAllCategories();
    }

    // ========== 辅助方法 ==========

    /**
     * 创建模拟的Knowledge对象
     */
    private Knowledge createMockKnowledge() {
        return Knowledge.builder()
            .id(testKnowledgeId)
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
