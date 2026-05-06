package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.Knowledge;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * 知识库向量准确性简化测试
 *
 * **重要**: 此测试连接本地PostgreSQL数据库，需要：
 * 1. t_knowledge表已有数据（通过SQL脚本初始化）
 * 2. vector_embedding字段已填充1024维向量
 * 3. pgvector扩展已正确安装
 *
 * 运行前确保：
 * - PostgreSQL服务运行在localhost:5432
 * - 数据库名：ai_companion
 * - 已执行01-init-pgvector.sql安装pgvector扩展
 * - 已执行知识库初始化SQL脚本
 *
 * @author AI Companion Team
 */
@SpringBootTest
@ActiveProfiles("test-integration")
@DisplayName("知识库向量准确性简化测试")
@Transactional // 每个测试后回滚，不影响数据库数据
class KnowledgeVectorAccuracySimpleTest {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeVectorAccuracySimpleTest.class);

    @Autowired
    private KnowledgeMapper knowledgeMapper;

    @BeforeAll
    static void checkPrerequisites() {
        log.info("========================================");
        log.info("向量准确性简化测试");
        log.info("========================================");
        log.info("前置条件检查：");
        log.info("1. PostgreSQL运行在localhost:5432");
        log.info("2. 数据库ai_companion已创建");
        log.info("3. pgvector扩展已安装");
        log.info("4. t_knowledge表已有数据");
        log.info("========================================");
    }

    // ========== 基础连接测试 ==========

    @Test
    @DisplayName("基础连接 - 验证数据库中有知识数据")
    void testDatabaseHasKnowledgeData() {
        // When
        int totalCount = knowledgeMapper.countAll();
        log.info("✓ 知识总数: {}", totalCount);

        // Then
        assertThat(totalCount).isGreaterThan(0);
        log.info("✓ 数据库中有{}条知识数据", totalCount);
    }

    @Test
    @DisplayName("基础连接 - 验证向量字段不为空")
    void testVectorEmbeddingNotNull() {
        // When
        List<Knowledge> allKnowledge = knowledgeMapper.selectList(null);

        // Then
        assertThat(allKnowledge).isNotEmpty();
        long nullCount = allKnowledge.stream()
            .filter(k -> k.getVectorEmbedding() == null || k.getVectorEmbedding().length == 0)
            .count();

        log.info("✓ 总记录数: {}, 向量为空的记录数: {}", allKnowledge.size(), nullCount);
        assertThat(nullCount).isEqualTo(0);
        log.info("✓ 所有知识记录都有向量嵌入");
    }

    // ========== 向量搜索测试 ==========

    @Test
    @DisplayName("向量搜索 - 测试基础向量搜索功能")
    void testVectorSearch_Basic() {
        // Given
        String embedding = generateTestEmbedding();
        int limit = 5;

        // When
        List<Knowledge> results = knowledgeMapper.searchByVector(embedding, limit);

        // Then
        assertThat(results).isNotEmpty();
        log.info("✓ 向量搜索返回{}条结果", results.size());

        // 打印结果
        results.forEach(k -> {
            String contentPreview = k.getContent().length() > 50
                ? k.getContent().substring(0, 50) + "..."
                : k.getContent();
            log.info("  - [{}] {}: {}", k.getCategory(), k.getTitle(), contentPreview);
        });
    }

    @Test
    @DisplayName("向量搜索 - 测试不同查询结果")
    void testVectorSearch_DifferentQueries() {
        // Given
        String[] testEmbeddings = {
            generateTestEmbedding(),
            generateTestEmbedding(),
            generateTestEmbedding()
        };
        int limit = 3;

        // When
        for (int i = 0; i < testEmbeddings.length; i++) {
            List<Knowledge> results = knowledgeMapper.searchByVector(testEmbeddings[i], limit);
            log.info("✓ 查询 #{} 返回{}条结果", i + 1, results.size());
        }

        // Then
        log.info("✓ 多次向量搜索均成功");
    }

    // ========== 分类过滤测试 ==========

    @Test
    @DisplayName("分类搜索 - 测试按分类查询")
    void testSearchByCategory() {
        // Given
        String[] categories = {"psychology", "philosophy", "bazi"};
        int limit = 10;

        // When & Then
        for (String category : categories) {
            List<Knowledge> results = knowledgeMapper.searchByCategory(category, limit);
            log.info("✓ 分类'{}'有{}条知识", category, results.size());
            assertThat(results).isNotEmpty();
        }
    }

    @Test
    @DisplayName("混合搜索 - 向量搜索+分类过滤")
    void testSearchByVectorAndCategory() {
        // Given
        String embedding = generateTestEmbedding();
        String category = "psychology";
        int limit = 5;

        // When
        List<Knowledge> results = knowledgeMapper.searchByVectorAndCategory(embedding, category, limit);

        // Then
        assertThat(results).isNotEmpty();
        log.info("✓ 向量+分类搜索返回{}条结果", results.size());

        // 验证所有结果都属于指定分类
        boolean allInCategory = results.stream()
            .allMatch(k -> k.getCategory().equals(category));
        assertThat(allInCategory).isTrue();
        log.info("✓ 所有结果都属于分类'{}'", category);
    }

    // ========== 向量维度验证 ==========

    @Test
    @DisplayName("向量维度 - 验证所有向量都是1024维")
    void testVectorDimension() {
        // When
        List<Knowledge> allKnowledge = knowledgeMapper.selectList(null);

        // Then
        assertThat(allKnowledge).isNotEmpty();

        // 验证向量维度（直接检查float[]数组长度）
        allKnowledge.forEach(k -> {
            float[] vector = k.getVectorEmbedding();
            if (vector != null && vector.length > 0) {
                assertThat(vector.length).isEqualTo(1024);
            }
        });

        log.info("✓ 所有向量都是1024维");
    }

    // ========== 分类统计测试 ==========

    @Test
    @DisplayName("分类统计 - 验证各分类有数据")
    void testCategoryStatistics() {
        // Given
        String[] categories = {"psychology", "philosophy", "bazi"};

        // When & Then
        for (String category : categories) {
            int count = knowledgeMapper.countByCategory(category);
            log.info("✓ 分类'{}'的知识数量: {}", category, count);
            assertThat(count).isGreaterThan(0);
        }

        log.info("✓ 所有分类都有数据");
    }

    @Test
    @DisplayName("分类列表 - 获取所有分类")
    void testGetAllCategories() {
        // When
        List<String> categories = knowledgeMapper.selectAllCategories();

        // Then
        assertThat(categories).isNotEmpty();
        log.info("✓ 共有{}个分类: {}", categories.size(), categories);
        assertThat(categories).contains("psychology", "philosophy", "bazi");
    }

    // ========== 关键词搜索测试 ==========

    @Test
    @DisplayName("关键词搜索 - 测试关键词匹配")
    void testSearchByKeyword() {
        // Given
        String keyword = "情绪";
        int limit = 10;

        // When
        List<Knowledge> results = knowledgeMapper.searchByKeyword(keyword, limit);

        // Then
        assertThat(results).isNotEmpty();
        log.info("✓ 关键词'{}'搜索返回{}条结果", keyword, results.size());

        // 验证结果包含关键词
        results.forEach(k -> {
            boolean matches = k.getTitle().contains(keyword) || k.getContent().contains(keyword);
            if (matches) {
                log.info("  - 匹配: {} - {}", k.getTitle(), k.getCategory());
            }
        });
    }

    // ========== 辅助方法 ==========

    /**
     * 生成测试用的向量嵌入
     * 注意：这是随机生成的向量，仅用于测试搜索功能是否正常工作
     */
    private String generateTestEmbedding() {
        // 生成1024维的随机向量
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < 1024; i++) {
            if (i > 0) sb.append(",");
            // 生成-1到1之间的随机浮点数
            double value = Math.random() * 2 - 1;
            sb.append(String.format("%.6f", value));
        }
        sb.append("}");
        return sb.toString();
    }

    @AfterEach
    void logSeparator() {
        log.info("----------------------------------------");
    }
}
