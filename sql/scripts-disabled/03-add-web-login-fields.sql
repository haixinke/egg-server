-- =====================================================
-- Web端登录支持：添加username和password字段
-- =====================================================
-- 迁移版本: 03
-- 创建时间: 2026-03-27
-- 描述: 添加用户名和密码字段，支持Web端登录
-- 安全特性:
--   - username: 唯一索引，可选字段
--   - password: BCrypt加密存储
-- =====================================================

-- 添加username字段（可选，Web登录用户）
ALTER TABLE t_user ADD COLUMN IF NOT EXISTS username VARCHAR(64);

-- ✅ 创建唯一索引（防止用户名重复）
CREATE UNIQUE INDEX IF NOT EXISTS idx_username ON t_user(username) WHERE username IS NOT NULL;

-- 添加password字段（BCrypt加密，长度255足够）
ALTER TABLE t_user ADD COLUMN IF NOT EXISTS password VARCHAR(255);

-- ✅ 修改wechat_openid为可选字段（Web登录用户没有微信OpenID）
ALTER TABLE t_user ALTER COLUMN wechat_openid DROP NOT NULL;

-- 添加注释
COMMENT ON COLUMN t_user.username IS '用户名（Web端登录用，唯一）';
COMMENT ON COLUMN t_user.password IS '密码（BCrypt加密存储）';

-- =====================================================
-- 测试数据（可选）
-- =====================================================
-- 创建测试用户（密码: test123，BCrypt加密后的值）
-- INSERT INTO t_user (username, password, nickname, created_at, updated_at, status)
-- VALUES ('test', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '测试用户', NOW(), NOW(), 1);

-- =====================================================
-- 验证脚本
-- =====================================================
-- 查看表结构
-- \d t_user

-- 查看索引
-- SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 't_user';

-- 查看所有用户（包括Web登录用户）
-- SELECT id, username, wechat_openid, nickname, status, created_at FROM t_user;
