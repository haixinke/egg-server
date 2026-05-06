-- 记忆关联表改造
-- 1. 新增 reason 字段
ALTER TABLE t_memory_relation ADD COLUMN IF NOT EXISTS reason VARCHAR(256);

-- 2. 删除旧的 related/effect 类型数据
DELETE FROM t_memory_relation WHERE relation_type IN ('related', 'effect');
