-- AI情感陪伴产品 - 验证pgvector索引和性能
-- 用于Step 10性能优化验证

-- ================================
-- 1. 检查pgvector扩展是否已安装
-- ================================
SELECT extname, extversion
FROM pg_extension
WHERE extname = 'vector';

-- ================================
-- 2. 检查t_memory表的索引
-- ================================
SELECT
    indexname,
    indexdef
FROM pg_indexes
WHERE tablename = 't_memory'
ORDER BY indexname;

-- ================================
-- 3. 检查hnsw索引参数
-- ================================
SELECT
    indexname,
    amname,
    reloptions,
    indexprs,
    indpred
FROM pg_index
JOIN pg_class ON pg_class.oid = indexrelid
JOIN pg_am ON pg_am.oid = pg_class.relam
WHERE pg_class.relname = 'idx_memory_vector';

-- ================================
-- 4. 分析索引大小
-- ================================
SELECT
    indexname,
    pg_size_pretty(pg_relation_size(indexname::regclass)) as size,
    pg_relation_size(indexname::regclass) as size_bytes
FROM pg_indexes
WHERE tablename = 't_memory'
  AND indexname LIKE '%vector%'
ORDER BY size_bytes DESC;

-- ================================
-- 5. 统计记忆表数据量
-- ================================
SELECT
    COUNT(*) as total_memories,
    COUNT(vector_embedding) as memories_with_vectors,
    pg_size_pretty(pg_total_relation_size('t_memory')) as table_size,
    pg_size_pretty(pg_relation_size('t_memory')) as data_size
FROM t_memory;

-- ================================
-- 6. 向量搜索性能测试（使用EXPLAIN ANALYZE）
-- ================================
-- 注意：需要至少有一条带向量的记忆数据才能执行

EXPLAIN (ANALYZE, BUFFERS, VERBOSE)
SELECT id, ai_pet_id, memory_type, subject, content, importance,
       1 - (vector_embedding <=> '[0.1, 0.1, 0.1]'::vector) AS similarity
FROM t_memory
WHERE ai_pet_id = 1
  AND vector_embedding IS NOT NULL
ORDER BY vector_embedding <=> '[0.1, 0.1, 0.1]'::vector
LIMIT 5;

-- ================================
-- 7. 验证hnsw索引是否被使用
-- ================================
EXPLAIN (ANALYZE, BUFFERS)
SELECT *,
       1 - (vector_embedding <=> '[0.1, 0.1, 0.1]'::vector) AS similarity
FROM t_memory
WHERE ai_pet_id = 1
  AND vector_embedding IS NOT NULL
ORDER BY vector_embedding <=> '[0.1, 0.1, 0.1]'::vector
LIMIT 10;

-- ================================
-- 8. 建议的复合索引（如果需要优化）
-- ================================
-- ai_pet_id + memory_type 复合索引
CREATE INDEX IF NOT EXISTS idx_memory_ai_type
ON t_memory(ai_pet_id, memory_type);

-- ai_pet_id + importance 复合索引（用于Top-N重要记忆查询）
CREATE INDEX IF NOT EXISTS idx_memory_ai_importance
ON t_memory(ai_pet_id, importance DESC);

-- 最近记忆查询的索引
CREATE INDEX IF NOT EXISTS idx_memory_created
ON t_memory(ai_pet_id, created_at DESC);

-- ================================
-- 9. 显示所有建议的索引
-- ================================
SELECT
    schemaname,
    tablename,
    indexname,
    indexdef
FROM pg_indexes
WHERE tablename = 't_memory'
ORDER BY indexname;
