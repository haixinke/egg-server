-- AI情感陪伴产品 - 数据库初始化脚本
-- 此脚本在Docker容器启动时自动执行

-- ============================================
-- 1. 启用pgvector扩展
-- ============================================
CREATE EXTENSION IF NOT EXISTS vector;

-- 验证pgvector安装
SELECT extname, extversion FROM pg_extension WHERE extname = 'vector';

-- ============================================
-- 2. 创建基础表结构
-- ============================================

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    wechat_openid VARCHAR(128) UNIQUE,
    wechat_unionid VARCHAR(128),
    nickname VARCHAR(100),
    avatar_url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- AI宠物表
CREATE TABLE IF NOT EXISTS ai_pets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(500),
    birth_date TIMESTAMP NOT NULL,  -- 激活时间，用于计算八字

    -- 八字信息
    year_element VARCHAR(10),    -- 年干支（如：甲子）
    month_element VARCHAR(10),   -- 月干支
    day_element VARCHAR(10),     -- 日干支
    hour_element VARCHAR(10),    -- 时干支
    main_element VARCHAR(10),    -- 主五行（金木水火土）

    -- 性格参数（0-1范围）
    rationality DECIMAL(3,2) DEFAULT 0.5 CHECK (rationality BETWEEN 0 AND 1),
    empathy DECIMAL(3,2) DEFAULT 0.5 CHECK (empathy BETWEEN 0 AND 1),
    humor DECIMAL(3,2) DEFAULT 0.5 CHECK (humor BETWEEN 0 AND 1),

    -- 成长相关
    growth_level INT DEFAULT 1,
    total_dialogues INT DEFAULT 0,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 对话消息表（分区表，按季度分区）
CREATE TABLE IF NOT EXISTS dialogues (
    id BIGSERIAL,
    ai_pet_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('user', 'assistant')),
    content TEXT NOT NULL,

    -- 情绪分析
    user_emotion VARCHAR(50),

    -- Token统计
    prompt_tokens INT,
    completion_tokens INT,
    total_tokens INT,

    -- 时间相关
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- 主键必须包含分区键
    PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);

-- 创建当前季度分区
CREATE TABLE IF NOT EXISTS dialogues_2025_q1 PARTITION OF dialogues
    FOR VALUES FROM ('2025-01-01') TO ('2025-04-01');

-- 记忆表（使用pgvector存储向量）
CREATE TABLE IF NOT EXISTS memories (
    id BIGSERIAL PRIMARY KEY,
    ai_pet_id BIGINT NOT NULL REFERENCES ai_pets(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,

    -- 记忆内容
    content TEXT NOT NULL,
    memory_type VARCHAR(20) CHECK (memory_type IN ('fact', 'emotion', 'event')),

    -- 向量嵌入（1024维，用于智谱AI embedding-3）
    embedding vector(1024),

    -- 重要性评分（0-1）
    importance_score DECIMAL(3,2) DEFAULT 0.5,

    -- 提及次数（用于动态更新重要性）
    mention_count INT DEFAULT 0,

    -- 时间信息
    last_mentioned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- 软删除
    is_deleted BOOLEAN DEFAULT FALSE
);

-- 知识库表
CREATE TABLE IF NOT EXISTS knowledge_base (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(100) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    tags TEXT[],

    -- 向量嵌入（1024维）
    embedding vector(1024),

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- 3. 创建向量索引（HNSW算法）
-- ============================================

-- 记忆表向量索引
CREATE INDEX IF NOT EXISTS idx_memories_embedding
ON memories
USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 64);

-- 知识库向量索引
CREATE INDEX IF NOT EXISTS idx_knowledge_embedding
ON knowledge_base
USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 64);

-- ============================================
-- 4. 创建其他索引
-- ============================================

-- 用户表索引
CREATE INDEX IF NOT EXISTS idx_users_wechat ON users(wechat_openid);

-- AI宠物表索引
CREATE INDEX IF NOT EXISTS idx_ai_pets_user_id ON ai_pets(user_id);
CREATE INDEX IF NOT EXISTS idx_ai_pets_main_element ON ai_pets(main_element);

-- 对话表索引
CREATE INDEX IF NOT EXISTS idx_dialogues_ai_pet_id ON dialogues(ai_pet_id);
CREATE INDEX IF NOT EXISTS idx_dialogues_user_id ON dialogues(user_id);
CREATE INDEX IF NOT EXISTS idx_dialogues_created_at ON dialogues(created_at DESC);

-- 记忆表索引
CREATE INDEX IF NOT EXISTS idx_memories_ai_pet_id ON memories(ai_pet_id);
CREATE INDEX IF NOT EXISTS idx_memories_type ON memories(memory_type);
CREATE INDEX IF NOT EXISTS idx_memories_importance ON memories(importance_score DESC);
CREATE INDEX IF NOT EXISTS idx_memories_created_at ON memories(created_at DESC);

-- ============================================
-- 5. 创建更新触发器
-- ============================================

-- 更新updated_at字段的函数
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 为需要的表添加触发器
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_ai_pets_updated_at
    BEFORE UPDATE ON ai_pets
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_knowledge_updated_at
    BEFORE UPDATE ON knowledge_base
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================
-- 6. 插入示例数据（可选）
-- ============================================

-- 示例知识库条目（情感心理学）
INSERT INTO knowledge_base (category, title, content, tags)
VALUES
    ('情感心理学', '共情的艺术', '共情是理解他人感受的能力，是建立深度关系的基础。真正的共情不是简单地同情，而是设身处地地感受对方的情绪。', ARRAY['共情', '情感', '心理学']),
    ('生活哲学', '中庸之道', '中庸不是平庸，而是在极端之间找到平衡点。在情感陪伴中，既要理性分析，又要情感共鸣。', ARRAY['哲学', '平衡', '中庸']),
    ('八字知识', '五行特质', '木主仁，金主义，火主礼，水主智，土主信。不同五行的人有不同的性格特质。', ARRAY['八字', '五行', '性格']);

-- ============================================
-- 7. 验证安装
-- ============================================

-- 查看所有表
SELECT table_name, table_type
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;

-- 查看pgvector版本
SELECT * FROM pg_available_extensions WHERE name = 'vector';

-- 查看向量索引
SELECT indexname, indexdef
FROM pg_indexes
WHERE tablename IN ('memories', 'knowledge_base');

-- 完成提示
DO $$
BEGIN
    RAISE NOTICE '===========================================';
    RAISE NOTICE 'AI情感陪伴产品 - 数据库初始化完成！';
    RAISE NOTICE '===========================================';
    RAISE NOTICE '✅ pgvector扩展已安装';
    RAISE NOTICE '✅ 所有表已创建';
    RAISE NOTICE '✅ 向量索引已创建（HNSW算法）';
    RAISE NOTICE '✅ 触发器已设置';
    RAISE NOTICE '✅ 示例数据已插入';
    RAISE NOTICE '';
    RAISE NOTICE '数据库连接信息：';
    RAISE NOTICE '  Host: localhost';
    RAISE NOTICE '  Port: 5432';
    RAISE NOTICE '  Database: ai_companion';
    RAISE NOTICE '  Username: postgres';
    RAISE NOTICE '';
    RAISE NOTICE '测试连接：';
    RAISE NOTICE '  docker exec -it ai-companion-postgres psql -U postgres -d ai_companion';
    RAISE NOTICE '===========================================';
END $$;
