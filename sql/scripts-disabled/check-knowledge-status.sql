-- 知识库状态检查和手动初始化指南
-- 执行方式: psql -h localhost -U postgres -d ai_companion -f sql/check-knowledge-status.sql

-- 1. 检查表是否存在
SELECT
    tablename,
    schemaname
FROM pg_tables
WHERE tablename = 't_knowledge';

-- 2. 检查当前数据量
SELECT
    category,
    COUNT(*) as count
FROM t_knowledge
GROUP BY category
ORDER BY category;

-- 3. 查看示例数据（前5条）
SELECT
    id,
    category,
    title,
    LEFT(content, 50) as content_preview,
    array_length(tags, 1) as tag_count,
    CASE WHEN vector_embedding IS NULL THEN 'NULL' ELSE 'EXISTS' END as has_embedding
FROM t_knowledge
ORDER BY id
LIMIT 5;

-- 4. 如果数据为空，需要运行Java应用来初始化知识数据
-- 方式1: 通过ApplicationRunner自动初始化（推荐）
--   启动应用时会自动检测并初始化知识库
--   配置: knowledge.auto-init.enabled=true (默认启用)
--
-- 方式2: 通过REST API手动触发初始化
--   POST http://localhost:8080/api/v1/knowledge/init
--
-- 方式3: 运行初始化测试
--   cd ai-companion-backend/api
--   mvn spring-boot:run -Dknowledge.auto-init.enabled=true

-- 5. 验证向量索引是否存在
SELECT
    indexname,
    indexdef
FROM pg_indexes
WHERE tablename = 't_knowledge';
