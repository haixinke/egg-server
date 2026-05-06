-- Testcontainers数据库初始化脚本
-- 用于集成测试的数据库表和扩展

-- 启用pgvector扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- ================================
-- 1. 用户相关表
-- ================================

-- 用户表
CREATE TABLE IF NOT EXISTS t_user (
    id BIGSERIAL PRIMARY KEY,
    wechat_openid VARCHAR(128) UNIQUE NOT NULL,
    unionid VARCHAR(128),
    nickname VARCHAR(64),
    avatar_url VARCHAR(512),
    gender SMALLINT DEFAULT 0,
    birth_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1
);

CREATE INDEX idx_user_wechat ON t_user(wechat_openid);

-- AI宠物表
CREATE TABLE IF NOT EXISTS t_ai_pet (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    birth_datetime TIMESTAMP NOT NULL,
    eight_char VARCHAR(64),
    main_element VARCHAR(16),
    zodiac_sign VARCHAR(32),
    rationality DOUBLE DEFAULT 0.5,
    empathy DOUBLE DEFAULT 0.5,
    humor DOUBLE DEFAULT 0.5,
    level SMALLINT DEFAULT 1,
    experience INTEGER DEFAULT 0,
    version INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1,
    CONSTRAINT fk_ai_pet_user FOREIGN KEY (user_id) REFERENCES t_user(id),
    CONSTRAINT chk_personality_range CHECK (rationality BETWEEN 0 AND 1 AND empathy BETWEEN 0 AND 1 AND humor BETWEEN 0 AND 1)
);

CREATE INDEX idx_ai_pet_user ON t_ai_pet(user_id);

-- ================================
-- 2. 对话相关表
-- ================================

-- 对话会话表
CREATE TABLE IF NOT EXISTS t_conversation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    ai_pet_id BIGINT NOT NULL,
    title VARCHAR(256),
    message_count INTEGER DEFAULT 0,
    last_message_at TIMESTAMP,
    latest_emotion_type VARCHAR(32),
    latest_emotion_score DECIMAL(4,3),
    latest_emotion_reason VARCHAR(512),
    latest_emotion_confidence DECIMAL(4,3),
    latest_emotion_updated_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conversation_user FOREIGN KEY (user_id) REFERENCES t_user(id),
    CONSTRAINT fk_conversation_ai FOREIGN KEY (ai_pet_id) REFERENCES t_ai_pet(id)
);

CREATE INDEX idx_conversation_user ON t_conversation(user_id);
CREATE INDEX idx_conversation_ai ON t_conversation(ai_pet_id);

-- 消息表（简化版，不分区）
CREATE TABLE IF NOT EXISTS t_message (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role SMALLINT NOT NULL,
    content TEXT NOT NULL,
    emotion_score DECIMAL(4,3),
    emotion_type VARCHAR(32),
    message_id VARCHAR(128) UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_message_conversation FOREIGN KEY (conversation_id) REFERENCES t_conversation(id)
);

CREATE INDEX idx_message_conversation ON t_message(conversation_id);
CREATE INDEX idx_message_created_at ON t_message(created_at DESC);

-- ================================
-- 3. 记忆系统表
-- ================================

-- 记忆表（支持向量嵌入）
CREATE TABLE IF NOT EXISTS t_memory (
    id BIGSERIAL PRIMARY KEY,
    ai_pet_id BIGINT NOT NULL,
    memory_type VARCHAR(32) NOT NULL, -- fact, emotion, event
    subject VARCHAR(256) NOT NULL,
    content TEXT NOT NULL,
    vector_embedding VECTOR(1536), -- 智谱AI embedding-2维度
    importance DECIMAL(3,2) DEFAULT 0.5, -- 重要性 0-1
    mentioned_count INTEGER DEFAULT 0, -- 提及次数
    last_mentioned_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_memory_ai_pet FOREIGN KEY (ai_pet_id) REFERENCES t_ai_pet(id),
    CONSTRAINT chk_importance CHECK (importance >= 0 AND importance <= 1),
    CONSTRAINT chk_mentioned_count CHECK (mentioned_count >= 0)
);

-- 记忆表索引
CREATE INDEX idx_memory_ai_pet ON t_memory(ai_pet_id);
CREATE INDEX idx_memory_type ON t_memory(memory_type);
CREATE INDEX idx_memory_importance ON t_memory(importance DESC);
CREATE INDEX idx_memory_last_mentioned ON t_memory(last_mentioned_at DESC);

-- 向量相似度搜索索引（hnsw）
CREATE INDEX idx_memory_vector_hnsw ON t_memory USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 记忆关系表
CREATE TABLE IF NOT EXISTS t_memory_relation (
    id BIGSERIAL PRIMARY KEY,
    source_memory_id BIGINT NOT NULL,
    target_memory_id BIGINT NOT NULL,
    relation_type VARCHAR(32) NOT NULL, -- cause, temporal, entity
    reason VARCHAR(256),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_relation_source FOREIGN KEY (source_memory_id) REFERENCES t_memory(id) ON DELETE CASCADE,
    CONSTRAINT fk_relation_target FOREIGN KEY (target_memory_id) REFERENCES t_memory(id) ON DELETE CASCADE,
    CONSTRAINT chk_no_self_relation CHECK (source_memory_id != target_memory_id)
);

-- 记忆关系表索引
CREATE INDEX idx_relation_source ON t_memory_relation(source_memory_id);
CREATE INDEX idx_relation_target ON t_memory_relation(target_memory_id);
CREATE INDEX idx_relation_type ON t_memory_relation(relation_type);

-- ================================
-- 4. LLM配置表（可选）
-- ================================

CREATE TABLE IF NOT EXISTS t_llm_config (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(64) NOT NULL, -- zhipu, kimi, qwen
    model VARCHAR(128) NOT NULL,
    api_key TEXT NOT NULL, -- 加密存储
    api_endpoint VARCHAR(512),
    priority INTEGER DEFAULT 100,
    is_primary BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_llm_provider ON t_llm_config(provider);
CREATE INDEX idx_llm_priority ON t_llm_config(priority);
CREATE INDEX idx_llm_active ON t_llm_config(is_active) WHERE is_active = TRUE;
