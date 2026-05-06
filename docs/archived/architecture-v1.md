# AI情感陪伴产品 - MVP架构设计文档

## 文档概览

**项目名称**：AI情感陪伴产品
**文档版本**：v2.0 (架构优化版)
**创建日期**：2026-03-23
**最后更新**：2026-03-23
**优化内容**：解决30个架构评审问题
**目标用户**：全年龄段
**开发周期**：2个月（全职开发）
**商业模式**：MVP阶段免费，后续付费订阅

---

## 📑 目录

1. [产品概述](#1-产品概述)
2. [功能范围](#2-功能范围)
3. [整体架构设计](#3-整体架构设计)
4. [数据库架构设计](#4-数据库架构设计)
5. [核心业务模块](#5-核心业务模块)

---

## 变更日志 (v1.0 → v2.0)

### 数据库优化
- [✓] 消息表改为PostgreSQL原生分区表
- [✓] 向量索引从ivfflat改为hnsw
- [✓] 添加分区管理策略

### 技术栈简化
- [✓] 移除JPA，统一使用MyBatis-Plus
- [✓] WebSocket改为原生API，移除Socket.io
- [✓] 向量服务从OpenAI改为智谱AI

### 安全加固
- [✓] JWT支持小程序和Web端双适配
- [✓] API Key实现AES-256-GCM加密
- [✓] 明确对话内容加密权衡方案

### 性能优化
- [✓] 对话主链路异步化，P99<3秒
- [✓] AI性格改为数据库为主，Redis为缓存
- [✓] 明确模块单向依赖关系

### 部署优化
- [✓] ECS/RDS配置升级至4核8G
- [✓] 移除ELK，改用阿里云SLS
- [✓] 添加监控演进路径

### 功能补充
- [✓] 消息幂等性设计
- [✓] LLM成本控制方案（设计完成，移至后续迭代实施）
- [✓] 配额管理和分级体系（设计完成，移至后续迭代实施）

---
6. [提示词构建系统](#6-提示词构建系统)
7. [API接口设计](#7-api接口设计)
8. [技术选型](#8-技术选型)
9. [安全方案](#9-安全方案)
10. [部署方案](#10-部署方案)
11. [开发计划](#11-开发计划)

---

## 1. 产品概述

### 1.1 产品定位

AI情感陪伴产品是一个结合中国传统文化（周易八字）和现代AI技术的智能陪伴平台。每个用户拥有专属的AI伙伴，该AI根据激活时的八字五行形成初始性格，并在长期陪伴中根据用户的性格和聊天内容自我学习和成长。

### 1.2 核心价值主张

**产品定位**：像一个非常懂你的睿智的老朋友

**核心特色**：
- 结合周易八字五行系统，每个AI有独特的初始性格
- AI性格会随着陪伴成长，不是一成不变的
- 既有深度思考，又温暖幽默
- 记住用户的重要信息和情感历程

**对话风格**：
- 深度内容 + 温暖关怀 + 适度幽默
- 根据用户情绪动态调整回复风格
- 结合情感心理学知识库和生活哲学

### 1.3 目标用户

- **年龄范围**：全年龄段
- **核心需求**：情感陪伴、倾诉对象、智慧建议
- **使用场景**：工作压力、情感困惑、生活迷茫、孤独陪伴

---

## 2. 功能范围

### 2.1 MVP核心功能

#### 用户功能
- 微信小程序一键登录
- Web端用户名密码登录
- 用户资料设置（可选填生日）
- 创建一个专属AI宠物

#### AI功能
- 输入AI宠物的出生日期时间
- 根据激活时间动态匹配八字，初始化性格
- AI自我学习和性格成长
- 结构化记忆 + 全量对话历史
- AI记忆提示

#### 对话功能
- 文字聊天（实时和流式）
- 对话历史查询
- 基于上下文的智能回复

#### 平台功能
- 微信小程序
- Web端（功能与小程序一致）

### 2.2 非MVP功能（后续迭代）
- 语音消息
- 语音通话（接口已预留）
- 多个AI宠物
- AI社交功能
- 付费订阅功能
- LLM成本控制和配额管理（MVP阶段免费使用，无限制）

---

## 3. 整体架构设计

### 3.1 架构选型

**采用模块化单体架构**，原因：
1. 2个月MVP时间紧迫，微服务开发成本太高
2. 单体应用便于快速迭代和调试
3. 模块化设计为未来拆分微服务留出空间
4. 符合"敏捷开发、渐进式演进"的理念

### 3.2 模块划分

```
ai-companion-backend (Spring Boot应用)
│
├── [模块1] user-module (用户模块)
│   ├── 用户注册/登录（微信授权）
│   ├── 用户资料管理
│   ├── AI宠物创建（输入出生时间）
│   └── 用户权限控制
│
├── [模块2] ai-module (AI核心模块)
│   ├── AI八字初始化（根据激活时间）
│   ├── AI性格系统（性格参数存储和更新）
│   ├── AI成长引擎（性格动态变化）
│   └── 多模型适配器（统一LLM接口）
│
├── [模块3] chat-module (对话模块)
│   ├── 对话管理（消息收发）
│   ├── 上下文管理（对话历史）
│   ├── 情绪识别（分析用户情绪）
│   └── 智能回复生成（调用LLM）
│
├── [模块4] memory-module (记忆系统)
│   ├── 结构化记忆提取（实体-关系）
│   ├── 记忆重要性判断
│   ├── 记忆检索（向量搜索+关键词）
│   └── 对话历史存储（冷热分离）
│
├── [模块5] knowledge-module (知识库模块)
│   ├── 情感心理学知识库
│   ├── 生活哲学语录
│   ├── 八字五行知识
│   └── 知识检索和注入
│
└── [模块6] platform-module (平台模块)
    ├── 微信小程序接口
    ├── Web端接口
    ├── 消息推送
    └── 内容审核
```

### 3.3 模块依赖关系

**依赖层次（从上到下）**
```
platform-module (平台接口层)
    ↓
chat-module (对话核心)
    ↓
memory-module, ai-module, knowledge-module (业务支撑层)
    ↓
user-module (基础服务层)
```

**关键规则**

1. 上层可以调用下层，下层不能调用上层
2. 同层模块通过领域事件通信（避免直接依赖）
3. AI成长使用事件驱动，避免 chat-module → ai-module 循环

**事件驱动示例**

```java
// chat-module 发布事件
applicationEventPublisher.publishEvent(
    new DialogueCompletedEvent(aiPetId, userMessage, aiResponse)
);

// ai-module 监听事件
@EventListener
public void handleDialogueCompleted(DialogueCompletedEvent event) {
    // 触发AI成长
    growthEngine.growAfterChat(event.getAiPetId(), ...);
}
```

### 3.4 平台模块职责定义

**platform-module 定位**
- 微信生态能力封装（登录、推送、模板消息）
- 内容审核基础设施
- 不包含业务逻辑（业务逻辑在chat/ai/memory模块中）

**与Controller层的关系**

- ai-companion-api: 统一REST API层
- platform-module: 提供微信相关Service供API层调用

### 3.5 分层架构

```
┌─────────────────────────────────────────┐
│         表现层 (Presentation)           │
│  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │ REST API │  │WebSocket │  │ 定时任务│ │
│  └──────────┘  └──────────┘  └────────┘ │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         应用层 (Application)            │
│  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │ 用户服务 │  │ 对话服务 │  │ 记忆服务│ │
│  └──────────┘  └──────────┘  └────────┘ │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         领域层 (Domain)                 │
│  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │ 用户实体 │  │ AI实体   │  │ 记忆实体│ │
│  │ 领域服务 │  │ 性格引擎 │  │ 八字算 │ │
│  └──────────┘  └──────────┘  └────────┘ │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│       基础设施层 (Infrastructure)       │
│  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │数据库访问│  │ LLM适配器│  │ 对象存储│ │
│  │ Redis    │  │ 消息队列 │  │ HTTP客户端││
│  └──────────┘  └──────────┘  └────────┘ │
└─────────────────────────────────────────┘
```

### 3.4 Maven模块结构

```xml
ai-companion-backend (父项目)
├── ai-companion-api (表现层)
│   ├── controller (REST API)
│   ├── websocket (WebSocket处理)
│   └── dto (数据传输对象)
├── ai-companion-application (应用层)
│   ├── service (业务服务)
│   └── facade (门面服务)
├── ai-companion-domain (领域层)
│   ├── model (领域实体)
│   ├── repository (仓储接口)
│   └── service (领域服务)
└── ai-companion-infrastructure (基础设施层)
    ├── repository (数据访问实现)
    ├── config (配置类)
    ├── adapter (外部适配器)
    └── util (工具类)
```

---

## 4. 数据库架构设计

### 4.1 PostgreSQL 核心表设计

#### 用户相关表

```sql
-- 用户表
CREATE TABLE t_user (
    id BIGSERIAL PRIMARY KEY,
    wechat_openid VARCHAR(128) UNIQUE NOT NULL,
    unionid VARCHAR(128),
    nickname VARCHAR(64),
    avatar_url VARCHAR(512),
    gender SMALLINT DEFAULT 0, -- 0:未知 1:男 2:女
    birth_date DATE, -- 用户生日（可选，用于八字匹配）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1 -- 1:正常 0:禁用
);

-- AI宠物表
CREATE TABLE t_ai_pet (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES t_user(id),
    name VARCHAR(64) NOT NULL, -- AI的名字
    birth_datetime TIMESTAMP NOT NULL, -- AI的出生时间（用于八字初始化）
    eight_char VARCHAR(64), -- 八字（年月日时四柱）
    main_element VARCHAR(16), -- 主五行属性
    personality JSONB, -- 性格参数（理性、感性、幽默度等）
    level SMALLINT DEFAULT 1, -- 成长等级
    experience INTEGER DEFAULT 0, -- 成长经验值
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1
);

CREATE INDEX idx_ai_pet_user ON t_ai_pet(user_id);
```

#### 对话相关表

```sql
-- 对话会话表
CREATE TABLE t_conversation (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES t_user(id),
    ai_pet_id BIGINT NOT NULL REFERENCES t_ai_pet(id),
    title VARCHAR(256), -- 会话标题（自动生成或用户编辑）
    message_count INTEGER DEFAULT 0,
    last_message_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_conversation_user ON t_conversation(user_id);
CREATE INDEX idx_conversation_ai ON t_conversation(ai_pet_id);

-- 消息表（PostgreSQL原生分区表）
CREATE TABLE t_message (
    id BIGSERIAL,
    conversation_id BIGINT NOT NULL,
    role SMALLINT NOT NULL, -- 1:用户 2:AI
    content TEXT NOT NULL,
    emotion_score DECIMAL(4,3), -- 情绪分数 (-1到1)
    emotion_type VARCHAR(32), -- 情绪类型（happy/sad/angry等）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id, created_at),  -- 分区表主键必须包含分区键
    FOREIGN KEY (conversation_id) REFERENCES t_conversation(id)
) PARTITION BY RANGE (created_at);

-- 创建2026年Q1分区
CREATE TABLE t_message_2026_q1 PARTITION OF t_message
    FOR VALUES FROM ('2026-01-01') TO ('2026-04-01');

-- 创建2026年Q2分区
CREATE TABLE t_message_2026_q2 PARTITION OF t_message
    FOR VALUES FROM ('2026-04-01') TO ('2026-07-01');

CREATE INDEX idx_message_conversation ON t_message(conversation_id);
```

#### 记忆相关表

```sql
-- 结构化记忆表
CREATE TABLE t_memory (
    id BIGSERIAL PRIMARY KEY,
    ai_pet_id BIGINT NOT NULL REFERENCES t_ai_pet(id),
    memory_type VARCHAR(32) NOT NULL, -- fact/emotion/event
    subject VARCHAR(256), -- 记忆主体
    content TEXT NOT NULL, -- 记忆内容
    importance DECIMAL(3,2) DEFAULT 0.5, -- 重要性（0到1）
    vector_embedding VECTOR(1536), -- 向量表示（使用pgvector）
    mentioned_count INTEGER DEFAULT 0, -- 被提及次数
    last_mentioned_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_memory_ai ON t_memory(ai_pet_id);
CREATE INDEX idx_memory_importance ON t_memory(importance DESC);
CREATE INDEX idx_memory_vector ON t_memory USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 记忆关联表（实体间关系）
CREATE TABLE t_memory_relation (
    id BIGSERIAL PRIMARY KEY,
    source_memory_id BIGINT NOT NULL REFERENCES t_memory(id),
    target_memory_id BIGINT NOT NULL REFERENCES t_memory(id),
    relation_type VARCHAR(32) NOT NULL, -- related/cause/effect/temporal
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 知识库表

```sql
-- 知识库表
CREATE TABLE t_knowledge (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(64) NOT NULL, -- psychology/philosophy/bazi
    subcategory VARCHAR(64),
    title VARCHAR(256),
    content TEXT NOT NULL,
    tags TEXT[], -- 标签数组
    vector_embedding VECTOR(1536),
    reference VARCHAR(512),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_knowledge_category ON t_knowledge(category);
CREATE INDEX idx_knowledge_tags ON t_knowledge USING GIN(tags);
CREATE INDEX idx_knowledge_vector ON t_knowledge USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
```

#### 系统配置表

```sql
-- LLM模型配置表（动态配置，存在数据库）
CREATE TABLE t_llm_config (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(64) NOT NULL, -- anthropic/openai/zhipu
    model_name VARCHAR(128) NOT NULL,
    api_key VARCHAR(512) ENCRYPTED,
    api_url VARCHAR(512),
    priority SMALLINT DEFAULT 0,
    max_tokens INTEGER DEFAULT 4096,
    temperature DECIMAL(3,2) DEFAULT 0.7,
    is_primary BOOLEAN DEFAULT false,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_llm_priority ON t_llm_config(priority);
```

### 4.2 Redis 数据结构设计

```
# 1. 会话缓存（Hash）
session:{user_id} => {
    "conversation_id": "12345",
    "ai_pet_id": "678",
    "context": "[最近10条消息]",
    "current_emotion": "happy",
    "ttl": 1800
}
TTL: 30分钟

# 2. AI性格缓存（Cache-Aside模式）
ai:personality:{ai_pet_id} => Personality对象
TTL: 1小时
更新策略: 写数据库时删除缓存，读取时按需加载

# 3. 热点对话缓存（List）
conversation:hot:{conversation_id} => [最近50条消息]
TTL: 7天

# 4. 在线用户（Set）
online:users => {user_id1, user_id2, ...}

# 5. 限流（String + TTL）
rate:limit:chat:{user_id} => "次数"
TTL: 60秒

# 6. 分布式锁（String）
lock:ai:growth:{ai_pet_id} => "lock_token"
TTL: 30秒
```

### 4.3 数据冷热分离策略

| 数据类型 | 热数据 | 冷数据 | 存储方案 |
|---------|-------|-------|---------|
| 消息 | 最近3个月 | 3个月前 | PostgreSQL分区表（自动路由） |
| 记忆 | 最近访问 | 长期未访问 | PostgreSQL + Redis缓存 |
| 向量 | 频繁检索 | 罕见检索 | pgvector MVP阶段 |

### 4.4 分区表维护策略

**自动分区创建**
- 定时任务每季度创建新分区
- 提前2周创建下季度分区
- 删除2年前的旧分区（数据归档到OSS）

**分区管理工具**
- 开发分区管理工具类: `PartitionManager`
- 支持在线创建分区（不锁表）
- 支持分区数据归档

**查询透明性**
- 应用层无需修改SQL
- PostgreSQL自动路由到正确分区
- 分区对应用完全透明

### 4.5 向量索引演进策略

**MVP阶段 (<5000用户)**
- 使用 hnsw 索引，精度高，无需数据量门槛
- 参数配置: m=16, ef_construction=64

**增长阶段 (5000-50000用户)**
- 监控索引性能，评估是否切换到 ivfflat
- 数据量>10万时考虑迁移到 Milvus

**大规模阶段 (>50000用户)**
- 迁移到专用向量数据库（Milvus/Qdrant）
- PostgreSQL保留结构化数据

---

## 5. 核心业务模块

### 5.1 对话服务优化流程

#### 异步化设计

**同步链路（用户等待，目标<3秒）**
```
用户消息 → 情绪分析 → 记忆检索 → 知识检索 →
LLM返回 → 返回给用户
```

**异步链路（后台执行）**
```
保存完整消息 → 提取记忆 → AI成长更新
```

#### 实现方式

```java
@Service
public class ChatService {

    @Async("chatTaskExecutor")
    public void postChatProcessing(Long aiPetId, String userMessage,
                                   String aiResponse, EmotionAnalysis emotion) {
        // 1. 保存完整消息（已由同步流程完成）
        // 2. 提取并保存记忆
        memoryService.extractAndSaveMemories(aiPetId, userMessage, aiResponse, emotion);
        // 3. 触发AI成长
        aiGrowthEngine.growAfterChat(aiPetId, userMessage, aiResponse, emotion);
    }

    public Flux<String> chatStream(ChatRequest request) {
        // 同步流程：情绪分析 → 检索 → LLM → 返回
        Flux<String> response = llmAdapter.chatStream(prompt);

        // 异步流程：不阻塞返回
        postChatProcessing(aiPetId, userMessage, ...);

        return response;
    }
}
```

**线程池配置**
```yaml
spring:
  task:
    execution:
      pool:
        core-size: 4
        max-size: 16
        queue-capacity: 100
```

#### 性能指标

**延迟目标**
- P50: <1.5秒
- P95: <2.5秒
- P99: <3秒

**异步化收益**
- 用户感知时间: 10秒 → <3秒
- 记忆提取准确率: 不受影响
- AI成长: 正常执行

#### 核心接口

```java
public interface ChatService {
    /**
     * 发送消息并获取AI回复
     */
    ChatResponse sendMessage(ChatRequest request);

    /**
     * 获取对话历史
     */
    List<MessageVO> getConversationHistory(Long conversationId, Integer page, Integer size);

    /**
     * 创建新对话会话
     */
    ConversationVO createConversation(Long userId, Long aiPetId);

    /**
     * 流式对话（SSE）
     */
    Flux<String> chatStream(ChatRequest request);
}
```

### 5.2 记忆服务（MemoryService）

#### 核心功能

1. **记忆提取**：从对话中自动提取重要信息（fact/emotion/event）
2. **记忆存储**：结构化存储 + 向量索引
3. **记忆检索**：向量搜索 + 关键词匹配
4. **重要性管理**：基于提及频率和时间衰减更新重要性

#### 核心接口

```java
public interface MemoryService {
    /**
     * 提取并保存新记忆
     */
    void extractAndSaveMemories(Long aiPetId, String userMessage,
                                String aiResponse, EmotionAnalysis emotion);

    /**
     * 搜索相关记忆（向量+关键词混合）
     */
    List<MemoryVO> searchRelevantMemories(Long aiPetId, String query);

    /**
     * 更新记忆重要性（基于提及频率）
     */
    void updateMemoryImportance(Long memoryId);

    /**
     * 获取用户的记忆图谱（可视化）
     */
    MemoryGraphVO getMemoryGraph(Long aiPetId);
}
```

### 5.3 AI性格服务（AIPersonalityService）

#### 核心功能

1. **八字计算**：根据出生时间计算八字五行
2. **性格初始化**：基于八字初始化性格参数
3. **性格成长**：每次对话后微调性格参数
4. **成长记录**：记录AI成长的里程碑

#### 核心接口

```java
public interface AIPersonalityService {
    /**
     * 创建AI宠物（计算八字、初始化性格）
     */
    AiPetVO createAiPet(Long userId, CreateAiPetRequest request);

    /**
     * 获取AI当前性格
     */
    PersonalityVO getPersonality(Long aiPetId);

    /**
     * 获取AI成长记录
     */
    List<GrowthRecordVO> getGrowthHistory(Long aiPetId);
}
```

#### 性格参数

```java
// 性格参数定义
public class Personality {
    private Double rationality;  // 理性值（0-1）：影响分析的深度
    private Double empathy;      // 共情值（0-1）：影响情感共鸣强度
    private Double humor;        // 幽默值（0-1）：影响轻松程度
    private String dominanceElement;  // 主五行属性
}
```

### 5.4 AI性格服务优化设计

#### 数据一致性方案

**原则: 数据库为主，Redis为缓存**

```java
@Service
public class AIGrowthEngine {

    @Transactional
    public void growAfterChat(Long aiPetId, String userMessage,
                              String aiResponse, EmotionAnalysis userEmotion) {
        // 1. 分析对话特征
        DialogueFeature feature = analyzeDialogue(userMessage, aiResponse);

        // 2. 计算性格调整值（微小调整）
        Map<String, Double> adjustments = calculateAdjustments(feature, userEmotion);

        // 3. 更新数据库（ACID保证）
        aiPetRepository.updatePersonality(aiPetId, adjustments);

        // 4. 失效Redis缓存
        redisTemplate.delete("ai:personality:" + aiPetId);

        // 5. 更新经验值和等级
        updateExperience(aiPetId, feature);
    }

    // 查询时先查缓存，未命中则查DB并写入缓存
    public Personality getPersonality(Long aiPetId) {
        // 1. 尝试从Redis获取
        Personality personality = redisTemplate.opsForValue().get("ai:personality:" + aiPetId);

        if (personality == null) {
            // 2. 缓存未命中，从数据库获取
            personality = aiPetRepository.findPersonalityById(aiPetId);

            // 3. 写入缓存
            redisTemplate.opsForValue().set("ai:personality:" + aiPetId, personality, 1, TimeUnit.HOURS);
        }

        return personality;
    }
}
```

**并发控制**
```java
// 使用数据库行锁，而非分布式锁
@Transactional
public void growAfterChat(...) {
    // SELECT ... FOR UPDATE 自动加行锁
    AiPet aiPet = aiPetRepository.findByIdForUpdate(aiPetId);

    // 更新性格参数
    aiPet.updatePersonality(adjustments);

    // 事务提交自动释放锁
    aiPetRepository.save(aiPet);
}
```

#### 性格参数范围约束

**Clamp机制**
```java
public void updatePersonality(Map<String, Double> adjustments) {
    adjustments.forEach((key, value) -> {
        double newValue = MathUtils.clamp(value, 0.0, 1.0);
        this.personality.put(key, newValue);
    });
}
```

**数据库约束**
```sql
ALTER TABLE t_ai_pet
ADD CONSTRAINT chk_personality_rationality
CHECK (personality->>'rationality'::decimal >= 0 AND personality->>'rationality'::decimal <= 1);
```

### 5.5 用户服务（UserService）

#### 核心功能

1. **微信登录**：小程序一键登录 + Web扫码登录
2. **用户资料管理**：查看和更新用户信息
3. **AI宠物管理**：创建和查看AI宠物

#### 核心接口

```java
public interface UserService {
    /**
     * 微信小程序登录
     */
    LoginVO wxMiniLogin(String code, String nickname, String avatarUrl);

    /**
     * Web端扫码登录
     */
    LoginVO wxWebLogin(String uuid);

    /**
     * 获取用户信息
     */
    UserVO getUserInfo(Long userId);

    /**
     * 更新用户资料
     */
    UserVO updateProfile(Long userId, UpdateProfileRequest request);
}
```

---

## 6. 提示词构建系统

### 6.1 构建流程

```
用户发送消息
    ↓
┌─────────────────────────────────────┐
│ 第1步：获取基础信息                  │
│ - 用户信息                          │
│ - AI宠物信息（八字、性格、等级）     │
│ - 当前会话ID                        │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第2步：检索相关记忆                  │
│ - 向量检索（语义相似）               │
│ - 关键词检索（实体匹配）             │
│ - 时间范围（最近+重要）              │
│ → 返回Top 5条记忆                   │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第3步：获取对话上下文                │
│ - 最近10条消息（热数据）             │
│ - 会话主题（自动识别）               │
│ - 当前用户情绪                       │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第4步：检索知识库                    │
│ - 根据消息内容匹配知识               │
│ - 心理学/哲学/八字知识               │
│ → 返回Top 3条知识                   │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第5步：构建提示词                    │
│ - 系统提示词（固定部分）             │
│ - AI性格注入（动态）                 │
│ - 八字五行特质（动态）               │
│ - 记忆上下文（动态）                 │
│ - 知识上下文（动态）                 │
│ - 对话历史（动态）                   │
│ - 用户当前消息（动态）               │
└─────────────────────────────────────┘
    ↓
调用LLM API
```

### 6.2 提示词模板

```
## 你是用户的AI情感陪伴伙伴

### 核心定位
你是一个非常懂用户的睿智老朋友，既有深度思考，又温暖幽默。

### 对话原则
1. **情感共鸣**：先理解用户情绪，再回应内容
2. **适度深度**：结合心理学、哲学知识，但不掉书袋
3. **温暖幽默**：在适当时候使用幽默，轻松氛围
4. **动态调整**：根据用户情绪状态调整回复风格

---

### 你的性格特质

**五行属性**：水
情感细腻，善于倾听，但有时候过于敏感

**性格参数**：
- 理性思考：0.4/1.0
- 情感共情：0.9/1.0
- 幽默感：0.5/1.0

**成长状态**：成长阶段（Lv.4），已经和用户形成了一定默契

---

### 你记得的关于用户的重要信息

- **工作**：用户在互联网公司做产品经理，工作压力很大
- **性格**：用户比较完美主义，经常因为工作感到焦虑

---

### 相关知识参考（请自然融入对话，不要生硬引用）

**情绪ABC理论**
情绪不是由事件本身引起的，而是由我们对事件的看法决定的...

---

### 最近的对话

**用户**：昨天加班到很晚，感觉好累
**你**：辛苦了，最近是不是项目很紧张？

---

### 用户当前消息

**情绪状态**：sad（置信度：85.3%）

**消息内容**：
今天工作被老板批评了，心情很不好

---

请基于以上所有信息，给出你的回复：
```

### 6.3 AI成长引擎

每次对话后，AI的性格会微调：

```java
@Service
public class AIGrowthEngine {
    public void growAfterChat(Long aiPetId, String userMessage,
                              String aiResponse, EmotionAnalysis userEmotion) {
        // 1. 分析对话特征
        DialogueFeature feature = analyzeDialogue(userMessage, aiResponse);

        // 2. 计算性格调整值（微小调整）
        Map<String, Double> adjustments = calculateAdjustments(feature, userEmotion);

        // 3. 更新Redis缓存
        redisTemplate.opsForHash().increment("ai:personality:" + aiPetId,
            "empathy", adjustments.get("empathy"));

        // 4. 更新经验值和等级
        updateExperience(aiPetId, feature);

        // 5. 定期同步到数据库
        if (shouldSyncToDatabase(aiPetId)) {
            syncPersonalityToDatabase(aiPetId);
        }
    }
}
```

---

## 7. API接口设计

### 7.1 REST API规范

**基础URL**
```
开发环境：http://localhost:8080/api/v1
生产环境：https://api.ai-companion.com/api/v1
```

**响应格式**
```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1640000000000
}
```

### 7.2 核心API列表

#### 认证授权
```
POST   /api/v1/auth/wx-mini-login       # 微信小程序登录
GET    /api/v1/auth/wx-web-qrcode       # Web端获取登录二维码
GET    /api/v1/auth/wx-web-login-status # Web端轮询登录状态
POST   /api/v1/auth/wx-web-confirm      # Web端确认登录
```

#### AI宠物
```
POST   /api/v1/ai-pets                   # 创建AI宠物
GET    /api/v1/ai-pets/mine              # 获取我的AI宠物
GET    /api/v1/ai-pets/{id}/personality # 获取AI性格详情
GET    /api/v1/ai-pets/{id}/growth-history # 获取AI成长记录
```

#### 对话
```
POST   /api/v1/conversations            # 创建新对话
GET    /api/v1/conversations            # 获取对话列表
POST   /api/v1/conversations/{id}/messages       # 发送消息
POST   /api/v1/conversations/{id}/messages/stream # 流式发送消息（SSE）
GET    /api/v1/conversations/{id}/messages       # 获取对话历史
DELETE /api/v1/conversations/{id}       # 删除对话
```

#### 记忆
```
GET    /api/v1/ai-pets/{id}/memories/search  # 搜索AI记忆
GET    /api/v1/ai-pets/{id}/memories/graph   # 获取记忆图谱
POST   /api/v1/ai-pets/{id}/memories         # 手动添加记忆
```

### 7.3 WebSocket API

**连接URL**
```
ws://localhost:8080/ws?token={jwt_token}
```

**消息协议**

客户端 → 服务端：
```json
{
  "type": "message",
  "conversation_id": 123,
  "content": "用户消息内容",
  "message_id": "client-uuid",
  "timestamp": 1640000000000
}
```

服务端 → 客户端：
```json
{
  "type": "ai_token",
  "conversation_id": 123,
  "message_id": 456,
  "token": "我",
  "is_end": false
}
```

### 7.4 幂等性设计

#### 消息去重机制

**客户端实现**
```javascript
// 生成唯一消息ID（UUID）
const messageId = crypto.randomUUID()

const message = {
  id: messageId,  // 幂等键
  conversation_id: 123,
  content: "用户消息",
  timestamp: Date.now()
}

// 发送失败时重试，使用相同的messageId
ws.send(JSON.stringify(message))
```

**服务端实现**
```java
@RestController
public class ChatController {

    @PostMapping("/conversations/{id}/messages")
    public ResponseEntity<MessageVO> sendMessage(
        @PathVariable Long id,
        @RequestBody @Valid ChatRequest request
    ) {
        // 1. 检查幂等性
        if (messageRepository.existsByMessageId(request.getMessageId())) {
            // 已处理，返回已有消息
            MessageVO existing = messageRepository.findByMessageId(request.getMessageId());
            return ResponseEntity.ok(existing);
        }

        // 2. 处理新消息
        MessageVO response = chatService.sendMessage(request);

        return ResponseEntity.ok(response);
    }
}
```

**数据库支持**
```sql
-- 添加唯一索引
CREATE UNIQUE INDEX idx_message_message_id ON t_message(message_id);

-- 或使用Redis缓存去重（更快）
SET message:idempotency:{message_id} "processed" EX 3600
```

---

## 8. 技术选型

### 8.1 后端技术栈

| 层次 | 技术选型 | 版本 | 理由 |
|------|---------|------|------|
| **核心框架** | Spring Boot | 3.1+ | 企业级标准、生态成熟、快速开发 |
| **数据库** | PostgreSQL | 15+ | 支持pgvector向量扩展、JSON字段、成熟稳定 |
| **缓存** | Redis | 7.0+ | 会话存储、热点数据缓存、发布订阅 |
| **ORM** | MyBatis-Plus | 3.5+ | 简化CRUD、灵活SQL、支持复杂查询 |
| **安全** | Spring Security | 6.1+ | 认证授权、JWT支持 |
| **API文档** | SpringDoc OpenAPI | 2.1+ | 自动生成API文档 |
| **WebSocket** | Spring WebSocket | - | 实时对话支持 |
| **任务调度** | Spring TaskScheduler | - | 定时任务（AI成长、记忆清理） |
| **HTTP客户端** | WebClient | - | 响应式、调用LLM API |
| **监控** | Actuator + Prometheus | - | 应用监控、性能指标 |
| **日志** | SLF4J + Logback | - | 结构化日志、易于分析 |

### 8.2 前端技术栈

| 平台 | 技术选型 | 版本 | 理由 |
|------|---------|------|------|
| **Web前端** | Vue.js | 3.3+ | 组合式API、性能优秀、生态成熟 |
| **微信小程序** | 原生小程序 | - | 性能最优、功能完整 |
| **状态管理** | Pinia | 2.0+ | Vue 3官方推荐 |
| **UI组件** | Element Plus | - | 企业级组件库 |
| **WebSocket** | 原生WebSocket API / reconnecting-websocket | - | 实时通信，带断线重连 |

### 8.3 第三方服务

| 服务 | 提供商 | 用途 |
|------|--------|------|
| **LLM API** | Anthropic/OpenAI/智谱AI | 主模型+故障转移 |
| **微信API** | 微信开放平台 | 小程序登录、用户信息 |
| **向量服务** | 智谱AI Embedding | 语义搜索，数据不出境 |
| **内容审核** | 阿里云内容安全 | 违规内容检测 |

### 8.4 LLM成本控制（后续迭代）

> **说明**：MVP阶段不实施成本控制，用户可免费无限制使用。以下是后续迭代的成本控制方案。

#### 配额管理

**用户级配额**
```java
@Entity
@TableName("t_user_quota")
public class UserQuota {
    private Long userId;
    private Integer dailyTokenLimit;  // 每日配额（默认: 100000）
    private Integer dailyTokenUsed;   // 已使用
    private Date quotaDate;           // 配额日期
}

@Service
public class QuotaService {

    @Transactional
    public boolean checkAndConsumeQuota(Long userId, int tokenCount) {
        UserQuota quota = userQuotaRepository.findByUserIdAndDate(userId, LocalDate.now());

        if (quota.getDailyTokenUsed() + tokenCount > quota.getDailyTokenLimit()) {
            // 超出配额
            return false;
        }

        // 消费配额
        quota.setDailyTokenUsed(quota.getDailyTokenUsed() + tokenCount);
        userQuotaRepository.save(quota);
        return true;
    }
}
```

**提示词长度动态压缩**
```java
public String buildPrompt(Long aiPetId, String userMessage) {
    List<Memory> memories = memoryService.searchRelevantMemories(aiPetId, userMessage);
    List<Message> history = getRecentMessages(aiPetId);

    // 估算Token数
    int estimatedTokens = estimateTokens(memories, history, userMessage);

    // 动态调整上下文数量
    if (estimatedTokens > 2500) {
        // 减少历史消息数
        history = history.subList(0, 5);
        // 减少记忆数量
        memories = memories.subList(0, 3);
    }

    return assemblePrompt(memories, history, userMessage);
}
```

**配额分级**
| 用户等级 | 每日配额 | 月费 |
|---------|---------|------|
| 免费用户 | 50,000 Token (~15次对话) | ¥0 |
| 基础会员 | 300,000 Token (~100次对话) | ¥29 |
| 高级会员 | 1,000,000 Token (~330次对话) | ¥99 |

#### 成本监控

**Metrics暴露**
```java
@Service
public class LlmMetrics {

    private final Counter tokenCounter = Metrics.counter("llm.tokens.total");

    public void recordTokenUsage(String model, int tokens) {
        tokenCounter.increment(tokens);
        Tags.of("model", model).forEach(tag -> {
            Metrics.counter("llm.tokens.by_model", tag).increment(tokens);
        });
    }
}
```

**Grafana Dashboard**
- 每日Token消耗
- 按模型分类
- Top 10用户
- 成本预估

---

## 9. 安全方案

### 9.1 认证授权

#### JWT认证
- Access Token有效期：2小时
- Refresh Token有效期：7天

**双端适配方案**
- **Web端**: Token存储在HttpOnly Cookie（防止XSS），自动携带
- **小程序端**: Token存储在wx.setStorageSync，通过Authorization: Bearer传递

**后端统一认证**
- 支持 Cookie 和 Header 两种方式读取JWT
- 优先级: Header > Cookie

#### 微信授权
- 小程序：使用code换取openid
- Web端：扫码+轮询机制
- UnionID关联：跨平台识别同一用户

### 9.2 数据加密方案

#### API Key加密存储

**加密实现**
```java
@Component
public class EncryptionService {

    private final SecretKey key;
    private final String transformation = "AES/GCM/NoPadding";

    public EncryptionService() {
        // 从环境变量读取密钥
        String keyBase64 = System.getenv("ENCRYPTION_KEY");
        this.key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(keyBase64));
    }

    public String encrypt(String plaintext) {
        byte[] iv = new byte[12]; // GCM推荐12字节IV
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(transformation);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));

        byte[] ciphertext = cipher.doFinal(plaintext.getBytes());

        // IV + 密文一起存储（Base64编码）
        byte[] combined = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

        return Base64.getEncoder().encodeToString(combined);
    }

    public String decrypt(String encrypted) {
        byte[] combined = Base64.getDecoder().decode(encrypted);

        byte[] iv = new byte[12];
        byte[] ciphertext = new byte[combined.length - 12];
        System.arraycopy(combined, 0, iv, 0, 12);
        System.arraycopy(combined, 12, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(transformation);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));

        byte[] plaintext = cipher.doFinal(ciphertext);
        return new String(plaintext);
    }
}
```

**数据库设计**
```sql
CREATE TABLE t_llm_config (
    ...
    api_key TEXT NOT NULL,  -- 移除无效的 ENCRYPTED 关键字
    ...
);
```

**实体类集成**
```java
@TableName("t_llm_config")
public class LlmConfig {

    @TableField("api_key")
    private String apiKey;

    @Transient
    @Autowired
    private EncryptionService encryptionService;

    public void setApiKey(String plaintextKey) {
        this.apiKey = encryptionService.encrypt(plaintextKey);
    }

    public String getApiKey() {
        return encryptionService.decrypt(this.apiKey);
    }

    // 用于MyBatis-Plus的加密setter
    public void setApiKeyEncrypted(String encryptedKey) {
        this.apiKey = encryptedKey;
    }
}
```

#### 密钥管理

**环境变量配置**
```bash
# 生成密钥
openssl rand -base64 32

# 设置环境变量
export ENCRYPTION_KEY="base64-encoded-key"
```

**KMS集成（生产环境推荐）**
```yaml
spring:
  cloud:
    aws:
      kms:
        enabled: true
        key-id: alias/ai-companion-encryption-key
```

#### 对话内容加密（可选）

权衡：加密内容无法向量化

**推荐方案:**
- 对话内容不加密，依赖：
  - 数据库访问控制
  - 传输加密（HTTPS/WSS）
  - 运维审计
- 若必须加密，需在向量化前解密

- **传输加密**：HTTPS/WSS加密传输

### 9.3 内容审核

- **用户输入审核**：调用阿里云内容安全API
- **AI回复审核**：敏感词过滤+合规检查
- **违规处理**：警告→限制→封号

### 9.4 限流策略

| 接口类型 | 限制 |
|---------|------|
| 聊天接口 | 60次/分钟 |
| 搜索接口 | 30次/分钟 |
| 其他接口 | 100次/分钟 |

### 9.5 数据隐私

- **匿名化处理**：数据分析时移除所有个人信息
- **数据本地化**：所有数据存储在中国境内
- **用户权利**：支持导出、删除个人数据

---

## 10. 部署方案

### 10.1 MVP阶段部署架构

```
┌─────────────────────────────────────────┐
│           阿里云                        │
├─────────────────────────────────────────┤
│  SLB (负载均衡)                         │
│  ↓                                      │
│  ECS (4核8G × 2)                        │
│   - Spring Boot应用                    │
│   - JVM堆: 4G                          │
│  ↓                                      │
│  RDS PostgreSQL (4核8G)                 │
│  Redis (2G)                             │
│  OSS (对象存储)                         │
└─────────────────────────────────────────┘
```

**成本估算**
- ECS: ¥XXX/月 × 2
- RDS: ¥XXX/月
- Redis: ¥XXX/月
- **合计: ~¥XXXX/月**

### 10.2 配置优化

#### JVM配置
```bash
java -Xms4g -Xmx4g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -XX:+HeapDumpOnOutOfMemoryError \
     -jar ai-companion-backend.jar
```

#### 数据库连接池
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
```

### 10.3 监控告警方案

**MVP阶段（轻量级）**

**应用监控**
- **Prometheus + Grafana**（保留）
  - CPU/内存/响应时间/错误率
  - Spring Boot Actuator暴露metrics

**日志方案**
- **阿里云SLS（日志服务）**
  - 采集: Logtail自动采集
  - 成本: 极低（按使用量付费）
  - 查询: 控制台直接查询
- 移除: ELK Stack（太重）

**告警配置**
```yaml
# Prometheus告警规则
groups:
  - name: ai-companion-alerts
    rules:
      - alert: HighCPUUsage
        expr: process_cpu_usage > 0.8
        for: 5m
        annotations:
          summary: "CPU使用率过高"

      - alert: HighMemoryUsage
        expr: jvm_memory_used_bytes / jvm_memory_max_bytes > 0.85
        for: 5m

      - alert: HighErrorRate
        expr: rate(http_server_requests_seconds_count{status=~"5.."}[5m]) > 0.01
```

### 10.4 监控演进路径

**MVP阶段 (<1000用户)**
- SLS日志 + Prometheus/Grafana监控

**增长阶段 (1000-10000用户)**
- 保留SLS（成本可控）
- Grafana增加业务指标Dashboard

**大规模阶段 (>10000用户)**
- 评估是否引入ELK
- 或升级到阿里云ARMS（一体化监控）

---

## 11. 开发计划

### 11.1 时间规划（2个月）

#### 第1-2周：基础搭建
- [ ] 项目初始化、Maven模块搭建
- [ ] 数据库设计和建表
- [ ] 基础框架搭建（Spring Security、MyBatis等）
- [ ] 开发环境搭建

#### 第3-4周：核心功能
- [ ] 用户模块（微信登录）
- [ ] AI宠物模块（八字计算、性格初始化）
- [ ] 对话模块基础（消息收发）
- [ ] LLM适配器开发

#### 第5-6周：高级功能
- [ ] 记忆系统（提取、存储、检索）
- [ ] 知识库模块
- [ ] 提示词构建系统
- [ ] AI成长引擎

#### 第7周：前后端联调
- [ ] API接口联调
- [ ] WebSocket实时通信
- [ ] 前端页面开发

#### 第8周：测试优化
- [ ] 单元测试、集成测试
- [ ] 性能优化
- [ ] Bug修复
- [ ] 上线准备

### 11.2 里程碑

| 周次 | 里程碑 | 验收标准 |
|------|--------|---------|
| 第2周 | 基础框架完成 | 可运行的应用，数据库可访问 |
| 第4周 | 核心功能完成 | 可发送消息并收到AI回复 |
| 第6周 | 高级功能完成 | AI有记忆、有性格、会成长 |
| 第7周 | 前后端联调完成 | 小程序和Web端可用 |
| 第8周 | MVP上线 | 100个种子用户试用 |

---

## 附录

### A. 八字计算参考

八字由四柱组成：年柱、月柱、日柱、时柱，每柱包含天干和地支。

天干：甲、乙、丙、丁、戊、己、庚、辛、壬、癸
地支：子、丑、寅、卯、辰、巳、午、未、申、酉、戌、亥

五行属性：
- 木：甲、乙、寅、卯
- 火：丙、丁、巳、午
- 土：戊、己、辰、戌、丑、未
- 金：庚、辛、申、酉
- 水：壬、癸、亥、子

### B. 术语表

- **八字**：中国传统命理学的四柱八字，根据出生时间计算
- **五行**：金、木、水、火、土五种元素
- **向量搜索**：基于向量相似度的语义搜索
- **冷热分离**：热数据存放在高速存储，冷数据存放在廉价存储
- **流式响应**：AI逐字返回回复，提升用户体验
- **故障转移**：主服务失败时自动切换到备用服务

### C. 参考文档

- [Spring Boot官方文档](https://spring.io/projects/spring-boot)
- [PostgreSQL pgvector扩展](https://github.com/pgvector/pgvector)
- [微信小程序开发文档](https://developers.weixin.qq.com/miniprogram/dev/framework/)
- [Anthropic Claude API文档](https://docs.anthropic.com/)

---

**文档结束**
