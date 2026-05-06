# AI情感陪伴产品 - MVP架构设计文档

## 架构概览

### 整体架构选型

**模块化单体架构**（MVP阶段）

**选择理由**：
1. 2个月快速交付，微服务开发成本过高
2. 单体应用便于快速迭代和调试
3. 模块化设计为未来拆分微服务预留空间
4. 符合"敏捷开发、渐进式演进"理念

**演进路径**：

- MVP（<5000用户）：模块化单体
- 增长（5000-50000用户）：评估模块边界，准备拆分
- 大规模（>50000用户）：微服务架构

### 系统分层架构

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
│  │ 消息队列 │  │ HTTP客户端││
│  └──────────┘  └──────────┘  └────────┘ │
└─────────────────────────────────────────┘
```

### 核心模块划分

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

### 模块依赖关系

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

**关键规则**：
1. 上层可以调用下层，下层不能调用上层
2. 同层模块通过领域事件通信（避免直接依赖）
3. AI成长使用事件驱动，避免 chat-module → ai-module 循环依赖

**事件驱动示例**：
```java
// chat-module 发布事件
applicationEventPublisher.publishEvent(
    new DialogueCompletedEvent(aiPetId, userMessage, aiResponse)
);

// ai-module 监听事件（事务提交后执行，确保数据一致性）
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void handleDialogueCompleted(DialogueCompletedEvent event) {
    growthTaskExecutor.execute(() ->
        growthEngine.growAfterChat(event.getAiPetId(), ...)
    );
}
```

## 核心业务流程设计

### 对话服务优化流程（异步化设计）

**同步链路（用户等待，目标P99<3秒）**
```
用户消息 → 幂等校验(messageId) → 情绪分析(缓存/关键词) →
Embedding计算 → [并行]记忆检索+知识检索 →
提示词构建(Token预算保护) → LLM调用 → 返回用户
```

**异步链路（后台执行，独立线程池并行）**
```
┌── memoryTaskExecutor ──┐  ┌── growthTaskExecutor ──┐
│ 1. LLM情绪分析          │  │ 1. AI成长更新           │
│    (结果缓存供下次使用)   │  │    (性格微调+经验更新)   │
│ 2. 记忆提取              │  └────────────────────────┘
│    (LLM辅助提取)         │
└─────────────────────────┘
```

**实现方式**：
```java
@Service
public class MessageServiceImpl implements MessageService {

    private final LLMProvider llmProvider; // QwenLLMProvider (@Primary)

    public SendMessageResponse sendMessage(SendMessageRequest request) {
        // Step 1: 幂等校验（messageId去重）
        Message existing = messageMapper.selectByMessageId(request.getMessageId());
        if (existing != null) return buildResponse(existing);

        // Step 2: DB查询（对话、宠物、历史消息）
        // Step 3: 情绪分析（缓存命中 → 关键词快速判断，不调用LLM）
        // Step 4: Embedding计算一次 → 并行检索记忆+知识
        // Step 5: Token预算保护 → 构建提示词 → 调用LLM
        // Step 6: 事务内保存消息 + 发布事件

        // 异步后处理（独立线程池，互不阻塞）
        memoryTaskExecutor.execute(() -> extractMemoriesAndAnalyzeEmotion(...));
        // growthTaskExecutor 通过 @TransactionalEventListener 自动触发
    }

    // 流式响应：MVP暂不实现，后续迭代
    // public Stream<String> chatStream(LLMRequest request) {
    //     throw new UnsupportedOperationException("流式调用暂未实现");
    // }
}
```

**事件驱动异步处理**：
```java
@Component
public class GrowthEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDialogueCompleted(DialogueCompletedEvent event) {
        // 事务提交后触发，确保消息已持久化
        growthTaskExecutor.execute(() ->
            growthEngine.growAfterChat(event.getAiPetId(), ...)
        );
    }
}
```

> **设计决策**：不使用 `@Async`，因为无法与 `@TransactionalEventListener(AFTER_COMMIT)` 组合使用。
> 改用手动线程池提交（`executor.execute()`），确保事件在事务提交后、独立线程中执行。

**性能指标**：
- P50: <1.5秒
- P95: <2.5秒
- P99: <3秒

### 多模型LLM架构

**统一接口设计**：
```java
public interface LLMProvider {
    LLMResponse chat(LLMRequest request);
    Stream<String> chatStream(LLMRequest request); // MVP暂不实现
    String getProviderName();
}
```

**Provider实现**：

| Provider | 标注 | 用途 | 模型 |
|----------|------|------|------|
| `QwenLLMProvider` | `@Primary` | 主聊天模型 | qwen-turbo |
| `ZhipuLLMProvider` | `@Component` | 异步任务（Embedding等） | glm-4-air |
| `KimiLLMProvider` | stub | 预留，待实现 | moonshot-v1-8k |

**配置方式**（MVP阶段使用YAML，预留数据库动态配置）：
```yaml
llm:
  qwen:
    api-key: ${DASHSCOPE_API_KEY}
    api-url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
    model: qwen-turbo
    temperature: 0.7
    max-tokens: 1024
  zhipu:
    api-key: ${ZHIPU_API_KEY}
    model: glm-4-air
    timeout: 30
    max-retries: 3
```

**LLMFactory故障转移机制**（数据库驱动，MVP暂未启用）：
- 从 `t_llm_config` 表读取活跃配置，按优先级排序
- 跟踪失败Provider，60秒后重试
- 支持动态切换模型，无需重启
- 所有Provider共享统一 `LLMProvider` 接口

**Embedding服务**：
- 提供商：智谱AI
- 模型：`embedding-3`（2048维）
- Embedding结果一次计算，复用于记忆检索和知识检索

### 情绪分析架构

**三种策略（策略模式）**：

| 策略 | 实现 | 特点 | 使用场景 |
|------|------|------|----------|
| `KeywordEmotionAnalyzer` | 关键词匹配 | 快速、无LLM调用 | 同步路径（主链路） |
| `LLMEmotionAnalyzer` | 调用LLM分析 | 精确、高延迟 | 异步路径（后处理） |
| `HybridEmotionAnalyzer` | 先关键词后LLM | 平衡准确率和速度 | 异步路径（后处理） |

**配置选择**：`emotion.analyzer-type: hybrid`（keyword / llm / hybrid）

**同步路径（主链路，零LLM调用）**：
```
缓存命中（conversation表上次LLM分析结果）
  → 命中：直接使用缓存情绪
  → 未命中：关键词分析器快速判断（<1ms）
```

**异步路径（后处理，深度分析）**：
```
HybridEmotionAnalyzer（LLM参数独立配置）
  → model: qwen-turbo, temperature: 0.1, max-tokens: 200
  → 结果写入 conversation 表（latestEmotionType/Score/Reason）
  → 下次对话时缓存命中，避免重复LLM调用
```

> **设计决策**：情绪分析不放在同步主链路中调用LLM，保证P99延迟。
> 采用"延迟使用"策略——本次异步分析的结果供下次对话同步使用。

### AI成长引擎设计

**性格参数范围约束**：
```java
// Clamp机制
public void updatePersonality(Map<String, Double> adjustments) {
    adjustments.forEach((key, value) -> {
        double newValue = MathUtils.clamp(value, 0.0, 1.0);
        this.personality.put(key, newValue);
    });
}
```

**数据一致性方案**（MVP阶段直接使用数据库，后续引入Redis缓存优化）：
```java
@Service
public class AIGrowthEngine {

    @Transactional
    public void growAfterChat(Long aiPetId, String userMessage,
                              String aiResponse, EmotionAnalysis userEmotion) {
        // 1. 分析对话特征
        DialogueFeature feature = analyzeDialogue(userMessage, aiResponse);

        // 2. 计算性格调整值（微小调整，0.01-0.02）
        Map<String, Double> adjustments = calculateAdjustments(feature, userEmotion);

        // 3. 更新数据库（ACID保证）
        aiPetRepository.updatePersonality(aiPetId, adjustments);

        // 4. 更新经验值和等级
        updateExperience(aiPetId, feature);
    }

    // 直接从数据库读取
    public Personality getPersonality(Long aiPetId) {
        return aiPetRepository.findPersonalityById(aiPetId);
    }
}
```

### 提示词构建流程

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
│ 第2步：Embedding + 并行检索         │
│ ├─ 计算用户消息Embedding（一次计算） │
│ ├─ [并行] 记忆检索（向量+关键词）    │
│ │   → Top 5条记忆                   │
│ └─ [并行] 知识检索（向量+关键词）    │
│     → Top 3条知识                   │
│ （CompletableFuture.allOf并行执行） │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第3步：获取对话上下文                │
│ - 最近5条消息（热数据）              │
│ - 当前用户情绪（缓存/关键词）        │
└─────────────────────────────────────┘
    ↓
┌─────────────────────────────────────┐
│ 第4步：构建提示词（Token预算保护）   │
│ - 计算上下文总Token数                │
│ - 超出预算时优先裁剪记忆/知识        │
│ - 系统提示词 + AI性格 + 八字特质     │
│ - 记忆上下文 + 知识上下文            │
│ - 对话历史 + 用户消息                │
└─────────────────────────────────────┘
    ↓
调用LLM API
```

## 数据库架构设计

### PostgreSQL 核心表设计

#### 消息表（PostgreSQL原生分区表）

```sql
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

**分区维护策略**：
- 定时任务每季度创建新分区
- 提前2周创建下季度分区
- 删除2年前的旧分区（数据归档到OSS）

#### 结构化记忆表（向量索引）

```sql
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
```

**向量索引演进策略**：

- MVP阶段（<5000用户）：hnsw索引，精度高
- 增长阶段（5000-50000用户）：监控性能，评估切换到ivfflat
- 大规模阶段（>50000用户）：迁移到Milvus专用向量数据库

#### 知识库表

```sql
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

### 缓存设计

> **MVP阶段**：所有数据直接使用PostgreSQL，暂不引入Redis。
> 后续用户量增长后，引入Redis做缓存优化（性格缓存、会话缓存、限流等）。

**情绪数据持久化**（PostgreSQL）：
- 存储位置：`t_conversation` 表的 `latestEmotionType`/`latestEmotionScore`/`latestEmotionReason` 字段
- 更新时机：异步LLM情绪分析完成后写入
- 使用方式：同步主链路读取缓存结果，避免LLM调用

## 安全架构设计

### 认证授权

**JWT双端适配方案**：
- **Web端**: 通过Authorization: Bearer传递
- **小程序端**: Token存储在wx.setStorageSync，通过Authorization: Bearer传递
- **后端统一认证**: 只支持 Header 读取JWT认证

### 数据加密

**API Key加密存储**（AES-256-GCM）：

```java
@Component
public class EncryptionService {

    private final SecretKey key;
    private final String transformation = "AES/GCM/NoPadding";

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
}
```

**对话内容加密权衡**：
- 不加密对话内容，依赖：数据库访问控制、传输加密（HTTPS/WSS）、运维审计
- 原因：加密内容无法向量化
- 若必须加密，需在向量化前解密

### 内容审核

- **用户输入审核**：调用阿里云内容安全API
- **AI回复审核**：敏感词过滤+合规检查
- **违规处理**：警告→限制→封号

## 性能优化设计

### 对话主链路优化

**异步化收益**：
- 用户感知时间: 10秒 → <3秒
- 记忆提取准确率: 不受影响
- AI成长: 正常执行

**线程池配置**（三个独立线程池，职责隔离）：
```yaml
# 记忆任务线程池（记忆提取 + LLM情绪分析）
memoryTaskExecutor: core=4, max=16, queue=100

# AI成长任务线程池（性格微调 + 经验更新）
growthTaskExecutor: core=2, max=4, queue=50

# 消息异步任务线程池（通用消息处理）
messageTaskExecutor: core=4, max=16, queue=100
```

### 缓存策略

> **MVP阶段**：所有数据直接使用PostgreSQL，不使用Redis缓存。
> AI性格、会话数据等均直接读写数据库，后续用户量增长后引入Redis做缓存优化。

**情绪数据**（PostgreSQL持久化）：
- 存储位置：`t_conversation` 表的 `latestEmotionType`/`latestEmotionScore`/`latestEmotionReason` 字段
- 更新时机：异步LLM情绪分析完成后写入
- 使用方式：同步主链路读取缓存结果，避免LLM调用

### 限流策略

| 接口类型 | 限制 |
|---------|------|
| 聊天接口 | 60次/分钟 |
| 搜索接口 | 30次/分钟 |
| 其他接口 | 100次/分钟 |

## 部署架构设计

### MVP阶段部署架构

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
│  OSS (对象存储)                         │
└─────────────────────────────────────────┘
```

### JVM配置

```bash
java -Xms4g -Xmx4g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -XX:+HeapDumpOnOutOfMemoryError \
     -jar ai-companion-backend.jar
```

### 数据库连接池配置

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
```

## 监控告警设计

### MVP阶段监控方案

**应用监控**：
- Prometheus + Grafana：CPU/内存/响应时间/错误率
- Spring Boot Actuator暴露metrics

**日志方案**：

- 阿里云SLS（日志服务）
- Logtail自动采集
- 成本极低（按使用量付费）

**告警配置**：
```yaml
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

---

**文档版本**：v1.1
**创建日期**：2026-03-26
**最后更新**：2026-04-02
