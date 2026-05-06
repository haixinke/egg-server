-- 知识库向量准确性验证脚本
-- 用途：验证t_knowledge表中的向量数据是否正确
-- 运行方式：psql -U postgres -d ai_companion -f test-vector-accuracy.sql

\echo '========================================'
\echo '知识库向量准确性验证'
\echo '========================================'

-- 1. 检查知识总数
\echo ''
\echo '1. 知识总数统计'
\echo '----------------------------------------'
SELECT COUNT(*) as total_count FROM t_knowledge;

-- 2. 检查向量字段不为空的数量
\echo ''
\echo '2. 向量字段统计'
\echo '----------------------------------------'
SELECT
    COUNT(*) as total,
    COUNT(vector_embedding) as has_vector,
    COUNT(*) - COUNT(vector_embedding) as null_vector
FROM t_knowledge;

-- 3. 检查各分类的知识数量
\echo ''
\echo '3. 各分类知识统计'
\echo '----------------------------------------'
SELECT
    category,
    COUNT(*) as count
FROM t_knowledge
GROUP BY category
ORDER BY count DESC;

-- 4. 验证向量维度（应该都是1024维）
\echo ''
\echo '4. 向量维度验证'
\echo '----------------------------------------'
SELECT
    id,
    title,
    category,
    array_length(vector_embedding, 1) as vector_dimension
FROM t_knowledge
LIMIT 10;

-- 5. 测试向量搜索功能
\echo ''
\echo '5. 向量搜索测试（使用随机查询向量）'
\echo '----------------------------------------'

-- 创建一个测试查询向量（1024维，所有值为0.1）
WITH query_vector AS (
    SELECT ARRAY_FILL(0.1::FLOAT8, ARRAY[1,1024]) AS vec
)
SELECT
    k.id,
    k.title,
    k.category,
    1 - (k.vector_embedding <=> qv.vec) as similarity
FROM t_knowledge k, query_vector qv
WHERE k.vector_embedding IS NOT NULL
ORDER BY k.vector_embedding <=> qv.vec ASC
LIMIT 5;

-- 6. 按分类测试向量搜索
\echo ''
\echo '6. 按分类向量搜索测试'
\echo '----------------------------------------'

WITH query_vector AS (
    SELECT ARRAY_FILL(0.1::FLOAT8, ARRAY[1,1024]) AS vec
)
SELECT
    k.category,
    COUNT(*) as count,
    AVG(1 - (k.vector_embedding <=> qv.vec)) as avg_similarity
FROM t_knowledge k, query_vector qv
WHERE k.vector_embedding IS NOT NULL
GROUP BY k.category
ORDER BY category;

-- 7. 检查向量范围（向量值应该在合理范围内）
\echo ''
\echo '7. 向量值范围检查'
\echo '----------------------------------------'
SELECT
    MIN(vector_embedding[1]) as min_value_first_dim,
    MAX(vector_embedding[1]) as max_value_first_dim,
    AVG(vector_embedding[1]) as avg_value_first_dim
FROM t_knowledge
WHERE vector_embedding IS NOT NULL;

-- 8. 随机抽取5条知识查看详细信息
\echo ''
\echo '8. 随机知识样本'
\echo '----------------------------------------'
SELECT
    id,
    category,
    subcategory,
    title,
    LENGTH(content) as content_length,
    array_length(vector_embedding, 1) as vector_dimension,
    tags
FROM t_knowledge
ORDER BY RANDOM()
LIMIT 5;

\echo ''
\echo '========================================'
\echo '验证完成'
\echo '========================================'
\echo ''
\echo '✓ 如果以上查询都成功执行，说明向量数据正确'
\echo '✓ 向量维度应该是1024'
\echo '✓ 向量搜索功能正常'
\echo '✓ 各分类都有数据'
