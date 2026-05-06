-- AI情感陪伴产品 - 数据库初始化脚本
-- 版本: v2.0
-- 创建日期: 2026-03-24

-- 启用pgvector扩展（必须在建表之前）
CREATE EXTENSION IF NOT EXISTS vector;

-- ================================
-- 1. 用户相关表
-- ================================

-- 用户表
CREATE TABLE IF NOT EXISTS t_user (
    id BIGSERIAL PRIMARY KEY,
    wechat_openid VARCHAR(128),
    unionid VARCHAR(128),
    nickname VARCHAR(64),
    avatar_url VARCHAR(512),
    gender SMALLINT DEFAULT 0, -- 0:未知 1:男 2:女
    birth_date DATE, -- 用户生日（可选，用于八字匹配）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    username VARCHAR(64),
    password VARCHAR(255),
    status SMALLINT DEFAULT 1 -- 1:正常 0:禁用
);

-- 用户表索引
CREATE UNIQUE INDEX idx_user_wechat ON t_user(wechat_openid) WHERE wechat_openid IS NOT NULL;
CREATE INDEX idx_user_unionid ON t_user(unionid);
CREATE INDEX idx_user_status ON t_user(status);
CREATE UNIQUE INDEX idx_username ON t_user(username) WHERE username IS NOT NULL;

-- AI宠物表
CREATE TABLE IF NOT EXISTS t_ai_pet (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL, -- AI的名字
    birth_datetime TIMESTAMP NOT NULL, -- AI的出生时间（用于八字初始化）
    eight_char VARCHAR(64), -- 八字（年月日时四柱）
    main_element VARCHAR(16), -- 主五行属性
    zodiac_sign VARCHAR(32), -- 西方星座（根据出生日期自动计算）
    rationality DOUBLE PRECISION DEFAULT 0.5, -- 理性值（0-1）
    empathy DOUBLE PRECISION DEFAULT 0.5, -- 共情值（0-1）
    humor DOUBLE PRECISION DEFAULT 0.5, -- 幽默值（0-1）
    level SMALLINT DEFAULT 1, -- 成长等级
    experience INTEGER DEFAULT 0, -- 成长经验值
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1,
    version INTEGER DEFAULT 0 -- 乐观锁版本号
);

-- AI宠物表索引和约束
ALTER TABLE t_ai_pet ADD CONSTRAINT fk_ai_pet_user FOREIGN KEY (user_id) REFERENCES t_user(id);
ALTER TABLE t_ai_pet ADD CONSTRAINT chk_personality_range CHECK (rationality BETWEEN 0 AND 1 AND empathy BETWEEN 0 AND 1 AND humor BETWEEN 0 AND 1);
CREATE INDEX idx_ai_pet_user ON t_ai_pet(user_id);
CREATE INDEX idx_ai_pet_level ON t_ai_pet(level);

-- ================================
-- 2. 对话相关表
-- ================================

-- 对话会话表
CREATE TABLE IF NOT EXISTS t_conversation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    ai_pet_id BIGINT NOT NULL,
    title VARCHAR(256), -- 会话标题（自动生成或用户编辑）
    message_count INTEGER DEFAULT 0,
    last_message_at TIMESTAMP,
    latest_emotion_type VARCHAR(32), -- 最新情绪类型（异步分析缓存）
    latest_emotion_score DECIMAL(4,3), -- 最新情绪分数 0-1（异步分析缓存）
    latest_emotion_reason VARCHAR(512), -- 最新情绪分析原因（异步分析缓存）
    latest_emotion_confidence DECIMAL(4,3), -- 最新情绪分析置信度 0-1（异步分析缓存）
    latest_emotion_updated_at TIMESTAMP, -- 最新情绪更新时间
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 对话会话表索引和约束
ALTER TABLE t_conversation ADD CONSTRAINT fk_conversation_user FOREIGN KEY (user_id) REFERENCES t_user(id);
ALTER TABLE t_conversation ADD CONSTRAINT fk_conversation_ai FOREIGN KEY (ai_pet_id) REFERENCES t_ai_pet(id);
CREATE INDEX idx_conversation_user ON t_conversation(user_id);
CREATE INDEX idx_conversation_ai ON t_conversation(ai_pet_id);
CREATE INDEX idx_conversation_last_msg ON t_conversation(last_message_at DESC);

-- 消息表（PostgreSQL原生分区表）
CREATE TABLE IF NOT EXISTS t_message (
    id BIGSERIAL,
    conversation_id BIGINT NOT NULL,
    role SMALLINT NOT NULL, -- 1:用户 2:AI
    content TEXT NOT NULL,
    emotion_score DECIMAL(4,3), -- 情绪分数 (-1到1)
    emotion_type VARCHAR(32), -- 情绪类型（happy/sad/angry等）
    message_id VARCHAR(64), -- 客户端生成的唯一ID（幂等性）
    chat_prompt TEXT, -- 调用LLM时的完整提示词（仅role=2，开发调试用，由配置开关控制）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);

-- 创建2026年分区
CREATE TABLE IF NOT EXISTS t_message_2026_q1 PARTITION OF t_message
    FOR VALUES FROM ('2026-01-01') TO ('2026-04-01');

CREATE TABLE IF NOT EXISTS t_message_2026_q2 PARTITION OF t_message
    FOR VALUES FROM ('2026-04-01') TO ('2026-07-01');

CREATE TABLE IF NOT EXISTS t_message_2026_q3 PARTITION OF t_message
    FOR VALUES FROM ('2026-07-01') TO ('2026-10-01');

CREATE TABLE IF NOT EXISTS t_message_2026_q4 PARTITION OF t_message
    FOR VALUES FROM ('2026-10-01') TO ('2027-01-01');

-- 消息表索引和约束
ALTER TABLE t_message ADD CONSTRAINT fk_message_conversation FOREIGN KEY (conversation_id) REFERENCES t_conversation(id);
ALTER TABLE t_message ADD CONSTRAINT uk_message_id UNIQUE (message_id, created_at);
CREATE INDEX idx_message_conversation ON t_message(conversation_id);
CREATE INDEX idx_message_created ON t_message(created_at DESC);
CREATE INDEX idx_message_role ON t_message(role);

-- ================================
-- 3. 记忆相关表
-- ================================

-- 结构化记忆表
CREATE TABLE IF NOT EXISTS t_memory (
    id BIGSERIAL PRIMARY KEY,
    ai_pet_id BIGINT NOT NULL,
    memory_type VARCHAR(32) NOT NULL, -- fact/emotion/event
    subject VARCHAR(256), -- 记忆主体
    content TEXT NOT NULL, -- 记忆内容
    importance DECIMAL(3,2) DEFAULT 0.5, -- 重要性（0到1）
    vector_embedding VECTOR(1024), -- 向量表示（智谱AI embedding-3）
    conversation_id BIGINT, -- 来源对话ID（用于信息追踪）
    mentioned_count INTEGER DEFAULT 0, -- 被提及次数
    last_mentioned_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 记忆表索引和约束
ALTER TABLE t_memory ADD CONSTRAINT fk_memory_ai_pet FOREIGN KEY (ai_pet_id) REFERENCES t_ai_pet(id);
ALTER TABLE t_memory ADD CONSTRAINT fk_memory_conversation FOREIGN KEY (conversation_id) REFERENCES t_conversation(id);
CREATE INDEX idx_memory_ai ON t_memory(ai_pet_id);
CREATE INDEX idx_memory_conversation ON t_memory(conversation_id);
CREATE INDEX idx_memory_importance ON t_memory(importance DESC);
CREATE INDEX idx_memory_type ON t_memory(memory_type);
-- hnsw向量索引（高性能近似搜索）
CREATE INDEX idx_memory_vector ON t_memory USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 记忆关联表（实体间关系）
CREATE TABLE IF NOT EXISTS t_memory_relation (
    id BIGSERIAL PRIMARY KEY,
    source_memory_id BIGINT NOT NULL,
    target_memory_id BIGINT NOT NULL,
    relation_type VARCHAR(32) NOT NULL, -- cause/temporal/entity
    reason VARCHAR(256),                -- LLM提取时给出的关联理由
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 记忆关联表索引和约束
ALTER TABLE t_memory_relation ADD CONSTRAINT fk_mr_source FOREIGN KEY (source_memory_id) REFERENCES t_memory(id);
ALTER TABLE t_memory_relation ADD CONSTRAINT fk_mr_target FOREIGN KEY (target_memory_id) REFERENCES t_memory(id);
CREATE INDEX idx_mr_source ON t_memory_relation(source_memory_id);
CREATE INDEX idx_mr_target ON t_memory_relation(target_memory_id);

-- ================================
-- 4. 知识库表
-- ================================

-- 知识库表
CREATE TABLE IF NOT EXISTS t_knowledge (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(64) NOT NULL, -- psychology/philosophy/bazi
    subcategory VARCHAR(64),
    title VARCHAR(256),
    content TEXT NOT NULL,
    tags TEXT[], -- 标签数组
    vector_embedding VECTOR(1024),
    reference VARCHAR(512),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 知识库表索引
CREATE INDEX idx_knowledge_category ON t_knowledge(category);
CREATE INDEX idx_knowledge_tags ON t_knowledge USING GIN(tags);
-- hnsw向量索引
CREATE INDEX idx_knowledge_vector ON t_knowledge USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- ================================
-- 5. 系统配置表
-- ================================

-- LLM模型配置表（动态配置，存在数据库）
CREATE TABLE IF NOT EXISTS t_llm_config (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(64) NOT NULL, -- anthropic/openai/zhipu
    model_name VARCHAR(128) NOT NULL,
    api_key TEXT NOT NULL, -- 加密存储
    api_url VARCHAR(512),
    priority SMALLINT DEFAULT 0,
    max_tokens INTEGER DEFAULT 4096,
    temperature DECIMAL(3,2) DEFAULT 0.7,
    is_primary BOOLEAN DEFAULT false,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- LLM配置表索引
CREATE INDEX idx_llm_priority ON t_llm_config(priority);
CREATE INDEX idx_llm_primary ON t_llm_config(is_primary) WHERE is_primary = true;
CREATE INDEX idx_llm_active ON t_llm_config(is_active) WHERE is_active = true;

-- ================================
-- 6. 分区维护函数
-- ================================

-- 分区管理存储过程
CREATE OR REPLACE FUNCTION create_next_quarter_partition()
RETURNS void AS $$
DECLARE
    current_quarter INT;
    next_quarter_start TEXT;
    next_quarter_end TEXT;
    next_quarter_name TEXT;
    next_year INT;
BEGIN
    current_quarter := EXTRACT(QUARTER FROM CURRENT_DATE);
    next_year := EXTRACT(YEAR FROM CURRENT_DATE);

    -- 计算下一季度
    IF current_quarter = 1 THEN
        next_quarter_start := next_year || '-04-01';
        next_quarter_end := next_year || '-07-01';
        next_quarter_name := 't_message_' || next_year || '_q2';
    ELSIF current_quarter = 2 THEN
        next_quarter_start := next_year || '-07-01';
        next_quarter_end := next_year || '-10-01';
        next_quarter_name := 't_message_' || next_year || '_q3';
    ELSIF current_quarter = 3 THEN
        next_quarter_start := next_year || '-10-01';
        next_quarter_end := (next_year + 1) || '-01-01';
        next_quarter_name := 't_message_' || next_year || '_q4';
    ELSE
        -- Q4，下一年的Q1
        next_year := next_year + 1;
        next_quarter_start := next_year || '-01-01';
        next_quarter_end := next_year || '-04-01';
        next_quarter_name := 't_message_' || next_year || '_q1';
    END IF;

    -- 检查分区是否已存在
    IF NOT EXISTS (
        SELECT 1 FROM pg_class WHERE relname = next_quarter_name
    ) THEN
        -- 创建分区
        EXECUTE format('CREATE TABLE IF NOT EXISTS %I PARTITION OF t_message
            FOR VALUES FROM (%L) TO (%L)',
            next_quarter_name, next_quarter_start, next_quarter_end);

        RAISE NOTICE 'Partition % created successfully', next_quarter_name;
    ELSE
        RAISE NOTICE 'Partition % already exists', next_quarter_name;
    END IF;
END;
$$ LANGUAGE plpgsql;

-- ================================
-- 7. 初始化数据（可选）
-- ================================

-- 插入默认LLM配置（需要手动更新API密钥）
INSERT INTO t_llm_config (provider, model_name, api_key, api_url, priority, is_primary, is_active)
VALUES
    ('zhipu', 'glm-4', 'your-zhipu-api-key', 'https://open.bigmodel.cn/api/paas/v4/chat/completions', 1, true, true),
    ('anthropic', 'claude-3-5-sonnet-20241022', 'your-anthropic-api-key', 'https://api.anthropic.com/v1/messages', 2, false, true)
ON CONFLICT DO NOTHING;

-- ================================
-- 8. 数据库版本标记
-- ================================

CREATE TABLE IF NOT EXISTS t_schema_version (
    id SERIAL PRIMARY KEY,
    version VARCHAR(20) NOT NULL UNIQUE,
    description TEXT,
    applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO t_schema_version (version, description)
VALUES ('v2.0', 'AI情感陪伴产品 MVP 架构 v2.0')
ON CONFLICT (version) DO NOTHING;

-- ================================
-- 8. 增量迁移
-- ================================

-- V2.1: 添加异步情绪缓存字段到对话表
ALTER TABLE t_conversation ADD COLUMN IF NOT EXISTS latest_emotion_type VARCHAR(32);
ALTER TABLE t_conversation ADD COLUMN IF NOT EXISTS latest_emotion_score DECIMAL(4,3);
ALTER TABLE t_conversation ADD COLUMN IF NOT EXISTS latest_emotion_reason VARCHAR(512);
ALTER TABLE t_conversation ADD COLUMN IF NOT EXISTS latest_emotion_updated_at TIMESTAMP;

-- V2.2: 添加conversation_id到记忆表（用于信息追踪）
ALTER TABLE t_memory ADD COLUMN IF NOT EXISTS conversation_id BIGINT;
