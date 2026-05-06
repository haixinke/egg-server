package com.aicompanion.integration;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 数据库索引验证测试
 *
 * 用于验证pgvector扩展、hnsw索引配置和性能
 *
 * @author AI Companion Team
 */
@Slf4j
@SpringBootTest(classes = TestConfig.class)
@ActiveProfiles("test-integration")
@DisplayName("数据库索引验证测试")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DatabaseIndexVerificationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Order(1)
    @DisplayName("验证pgvector扩展已安装")
    void verifyPgvectorExtensionInstalled() {
        // Given
        String sql = "SELECT extname, extversion FROM pg_extension WHERE extname = 'vector'";

        // When
        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

        // Then
        assertThat(results).isNotEmpty();
        Map<String, Object> extension = results.get(0);
        assertThat(extension.get("extname")).isEqualTo("vector");
        log.info("pgvector版本: {}", extension.get("extversion"));
    }

    @Test
    @Order(2)
    @DisplayName("验证t_memory表的所有索引")
    void verifyMemoryTableIndexes() {
        // Given
        String sql = """
            SELECT indexname, indexdef
            FROM pg_indexes
            WHERE tablename = 't_memory'
            ORDER BY indexname
            """;

        // When
        List<Map<String, Object>> indexes = jdbcTemplate.queryForList(sql);

        // Then
        assertThat(indexes).isNotEmpty();

        log.info("t_memory表索引列表:");
        indexes.forEach(idx -> {
            String indexName = (String) idx.get("indexname");
            String indexDef = (String) idx.get("indexdef");
            log.info("  - {} | {}", indexName, indexDef);
        });

        // 验证关键索引存在
        boolean hasVectorIndex = indexes.stream()
                .anyMatch(idx -> ((String) idx.get("indexname")).contains("vector"));
        assertThat(hasVectorIndex).isTrue();
    }

    @Test
    @Order(3)
    @DisplayName("验证hnsw索引参数配置")
    void verifyHnswIndexParameters() {
        // Given
        String sql = """
            SELECT
                pg_class.relname as indexname,
                pg_am.amname as index_type,
                pg_class.reloptions as options
            FROM pg_index
            JOIN pg_class ON pg_class.oid = indexrelid
            JOIN pg_am ON pg_am.oid = pg_class.relam
            WHERE pg_class.relname LIKE 'idx_memory_vector'
            """;

        // When
        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

        // Then
        assertThat(results).isNotEmpty();

        Map<String, Object> indexInfo = results.get(0);
        log.info("hnsw索引信息:");
        log.info("  - 索引名称: {}", indexInfo.get("indexname"));
        log.info("  - 索引类型: {}", indexInfo.get("index_type"));

        // reloptions 返回的是数组，需要处理
        Object options = indexInfo.get("options");
        if (options != null) {
            if (options instanceof java.sql.Array) {
                java.sql.Array array = (java.sql.Array) options;
                try {
                    String[] optionArray = (String[]) array.getArray();
                    log.info("  - 索引参数: {}", java.util.Arrays.toString(optionArray));
                } catch (Exception e) {
                    log.info("  - 索引参数: {}", options.toString());
                }
            } else {
                log.info("  - 索引参数: {}", options.toString());
            }
        }

        // 验证是hnsw索引
        assertThat(indexInfo.get("index_type")).isEqualTo("hnsw");
    }

    @Test
    @Order(4)
    @DisplayName("检查索引大小")
    void checkIndexSizes() {
        // Given
        String sql = """
            SELECT
                indexname,
                pg_size_pretty(pg_relation_size(indexname::regclass)) as size,
                pg_relation_size(indexname::regclass) as size_bytes
            FROM pg_indexes
            WHERE tablename = 't_memory'
              AND indexname LIKE '%vector%'
            ORDER BY size_bytes DESC
            """;

        // When
        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

        // Then
        log.info("向量索引大小:");
        results.forEach(idx -> {
            String indexName = (String) idx.get("indexname");
            String size = (String) idx.get("size");
            Long sizeBytes = (Long) idx.get("size_bytes");
            log.info("  - {} | {} | {} bytes", indexName, size, sizeBytes);
        });
    }

    @Test
    @Order(5)
    @DisplayName("统计记忆表数据量")
    void countMemoryTableStats() {
        // Given
        String sql = """
            SELECT
                COUNT(*) as total_memories,
                COUNT(vector_embedding) as memories_with_vectors,
                pg_size_pretty(pg_total_relation_size('t_memory')) as table_size
            FROM t_memory
            """;

        // When
        Map<String, Object> stats = jdbcTemplate.queryForMap(sql);

        // Then
        Long totalMemories = ((Number) stats.get("total_memories")).longValue();
        Long memoriesWithVectors = ((Number) stats.get("memories_with_vectors")).longValue();
        String tableSize = (String) stats.get("table_size");

        log.info("记忆表统计:");
        log.info("  - 总记忆数: {}", totalMemories);
        log.info("  - 带向量的记忆数: {}", memoriesWithVectors);
        log.info("  - 表大小: {}", tableSize);
    }

    @Test
    @Order(6)
    @DisplayName("分析向量搜索查询计划")
    void analyzeVectorSearchQueryPlan() {
        // Given - 先检查是否有数据
        String countSql = "SELECT COUNT(*) FROM t_memory WHERE vector_embedding IS NOT NULL";
        Long count = jdbcTemplate.queryForObject(countSql, Long.class);

        if (count == null || count == 0) {
            log.info("没有向量数据，跳过查询计划分析");
            return;
        }

        // When - 分析查询计划
        String sql = """
            EXPLAIN (ANALYZE, BUFFERS)
            SELECT id, ai_pet_id, memory_type, subject,
                   1 - (vector_embedding <=> '[0.1, 0.1, 0.1]'::vector) AS similarity
            FROM t_memory
            WHERE ai_pet_id IN (SELECT DISTINCT ai_pet_id FROM t_memory LIMIT 1)
              AND vector_embedding IS NOT NULL
            ORDER BY vector_embedding <=> '[0.1, 0.1, 0.1]'::vector
            LIMIT 5
            """;

        List<Map<String, Object>> plan = jdbcTemplate.queryForList(sql);

        // Then - 输出查询计划
        log.info("向量搜索查询计划:");
        plan.forEach(row -> {
            String planLine = (String) row.values().iterator().next();
            log.info("  {}", planLine);
        });
    }

    @Test
    @Order(7)
    @DisplayName("创建建议的复合索引")
    void createRecommendedCompositeIndexes() {
        // 创建建议的复合索引（如果不存在）

        // 1. ai_pet_id + memory_type 复合索引
        String sql1 = """
            CREATE INDEX IF NOT EXISTS idx_memory_ai_type
            ON t_memory(ai_pet_id, memory_type)
            """;
        jdbcTemplate.execute(sql1);
        log.info("✓ 创建索引: idx_memory_ai_type");

        // 2. ai_pet_id + importance 复合索引
        String sql2 = """
            CREATE INDEX IF NOT EXISTS idx_memory_ai_importance
            ON t_memory(ai_pet_id, importance DESC)
            """;
        jdbcTemplate.execute(sql2);
        log.info("✓ 创建索引: idx_memory_ai_importance");

        // 3. 最近记忆查询索引
        String sql3 = """
            CREATE INDEX IF NOT EXISTS idx_memory_created
            ON t_memory(ai_pet_id, created_at DESC)
            """;
        jdbcTemplate.execute(sql3);
        log.info("✓ 创建索引: idx_memory_created");
    }

    @Test
    @Order(8)
    @DisplayName("显示所有记忆表索引")
    void displayAllMemoryIndexes() {
        // Given
        String sql = """
            SELECT
                schemaname,
                tablename,
                indexname,
                indexdef
            FROM pg_indexes
            WHERE tablename = 't_memory'
            ORDER BY indexname
            """;

        // When
        List<Map<String, Object>> indexes = jdbcTemplate.queryForList(sql);

        // Then
        log.info("t_memory表所有索引 ({}个):", indexes.size());
        indexes.forEach(idx -> {
            String indexName = (String) idx.get("indexname");
            String indexDef = (String) idx.get("indexdef");
            log.info("  - {}", indexName);
            log.info("    {}", indexDef);
        });
    }
}
