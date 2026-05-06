# AI情感陪伴产品 MVP架构评审报告

**评审日期**：2026-03-23
**文档版本**：v1.0
**评审维度**：架构合理性、数据库设计、安全性、可扩展性、工程可行性、技术选型、运维部署

---

## 总体评价

这份架构文档整体思路清晰，模块划分合理，对于2个月MVP目标而言架构选型基本合适。但存在若干**中高风险问题**，若不提前解决，可能在MVP上线后或用户增长期造成严重技术债务甚至系统故障。

**综合评分：68/100**

| 维度 | 评分 | 说明 |
|------|------|------|
| 架构设计 | 7/10 | 模块化单体合适，但模块边界存在耦合风险 |
| 数据库设计 | 6/10 | 冷热分离方案有重大缺陷 |
| 安全方案 | 5/10 | 多处安全设计存在严重问题 |
| API设计 | 7/10 | 规范合理，但流式接口选型有问题 |
| 技术选型 | 6/10 | ORM双栈选型引入不必要复杂度 |
| 部署方案 | 5/10 | 规格严重不足，监控体系MVP过重 |
| 工程可行性 | 6/10 | 2个月内完成难度极高 |

---

## 一、架构设计问题

### 1.1 【高风险】模块间依赖关系未明确，存在循环依赖风险

**问题**：文档描述了6个模块，但没有定义模块间的依赖关系图。从业务流程来看：

- `chat-module` 依赖 `memory-module`（提取记忆）
- `chat-module` 依赖 `ai-module`（获取性格）
- `ai-module` 依赖 `chat-module`（对话后成长）← **潜在循环依赖**
- `platform-module` 没有清晰定义是否包含业务逻辑

**建议**：明确单向依赖关系：
```
platform-module
    → chat-module
    → memory-module, ai-module, knowledge-module
    → user-module（基础服务）
```
AI成长引擎应从 `ai-module` 内部通过事件（ApplicationEvent）消费对话数据，而非 `chat-module` 直接调用 `ai-module` 写操作。

---

### 1.2 【中风险】对话流程中同步操作过多，P99延迟将超标

**问题**：ChatService 的10步流程中，多数是同步操作：
- 情绪分析（调用LLM或本地模型）
- 向量检索记忆
- 知识库检索
- LLM调用（主链路）
- 保存AI回复
- 提取记忆（调用LLM）
- 触发AI成长

按保守估算，LLM响应2-5秒 + 向量检索100ms + 情绪分析500ms + 记忆提取2-3秒，**总链路可能超过10秒**，这对实时对话体验是灾难性的。

**建议**：

```
同步链路（用户等待）：
  情绪分析 → 记忆检索 → 知识检索 → LLM流式返回

异步链路（后台执行）：
  保存完整消息 → 提取记忆 → AI成长更新
  使用 @Async + 线程池，或引入轻量消息队列（Redis Stream）
```

---

### 1.3 【低风险】platform-module 职责不清

**问题**：`platform-module` 包含"微信小程序接口"和"Web端接口"，与其他模块的 Controller 层职责重叠。在 Maven 多模块结构中，`ai-companion-api` 已经是表现层，`platform-module` 的定位是业务模块还是接口模块？

**建议**：将内容审核从 `platform-module` 独立出来作为基础设施层能力（`ContentModerationAdapter`），`platform-module` 专注微信生态相关能力（推送、二维码、消息模板）。

---

## 二、数据库设计问题

### 2.1 【高风险】消息冷热分离方案不可用

**问题**：文档使用 `CREATE TABLE t_message_cold_202501 (LIKE t_message_hot INCLUDING ALL)` 手动建表，这个方案有致命缺陷：

1. **外键无法跨表**：`t_message_hot` 有 `REFERENCES t_conversation(id)`，手动建的冷表无法维护这个约束
2. **迁移需要停服或复杂事务**：没有说明数据如何从热表迁移到冷表，以及迁移期间的查询如何处理
3. **查询透明性**：历史对话查询时需要知道消息在哪个月的冷表，否则要遍历所有表

**建议**：使用 PostgreSQL 原生**表分区（Range Partitioning）**：
```sql
CREATE TABLE t_message (
    id BIGSERIAL,
    conversation_id BIGINT NOT NULL,
    role SMALLINT NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);

CREATE TABLE t_message_2026_q1 PARTITION OF t_message
    FOR VALUES FROM ('2026-01-01') TO ('2026-04-01');
```
分区表对应用层完全透明，查询 `t_message` 即可，PG 自动路由到正确分区。

---



### 2.2 【高风险】API Key 存储方案存在安全漏洞

**问题**：`t_llm_config.api_key VARCHAR(512) ENCRYPTED`，PostgreSQL 没有列级透明加密，`ENCRYPTED` 关键字在现代 PG 中是无效语法（早期版本的遗留语法，实际不做加密）。这意味着 API Key 实际是**明文存储**在数据库中的。

**建议**：

- 应用层在写入前用 AES-256 加密，读取后解密（密钥存在环境变量或 KMS）
- 至少要在代码层面明确这个加密/解密逻辑，而非依赖数据库

---



### 2.3 【中风险】向量索引参数不合理

**问题**：
```sql
CREATE INDEX idx_memory_vector ON t_memory
    USING ivfflat (vector_embedding vector_cosine_ops);
```
`ivfflat` 需要指定 `lists` 参数，默认值100。当数据量小于1000条时，ivfflat 的精度会急剧下降。MVP 阶段早期用户的记忆数量可能不足1000条，召回质量会很差。

**建议**：MVP 阶段使用 `hnsw` 索引代替 `ivfflat`：
```sql
CREATE INDEX idx_memory_vector ON t_memory
    USING hnsw (vector_embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
```
`hnsw` 无需数据量门槛，精度更高，适合 MVP 阶段。

---

### 2.5 【低风险】t_user 表缺少软删除和账户注销支持

**问题**：`status SMALLINT DEFAULT 1` 只有启用/禁用，没有账户注销（用户数据删除权）的状态。根据数据隐私要求，用户有权要求删除数据，但当前设计没有支持 GDPR/个人信息保护法的账户注销流程。

---

## 三、安全设计问题

### 3.1 【高风险】JWT 存储在 HttpOnly Cookie 与微信小程序不兼容

**问题**：文档说"Token存储：HttpOnly Cookie（防止XSS）"，但微信小程序的 WebView 不支持标准 Cookie 机制，小程序有自己的存储（`wx.setStorageSync`）。用了 HttpOnly Cookie 的方案将无法在小程序端运行。

**建议**：

- **Web端**：使用 HttpOnly Cookie（正确）
- **小程序端**：JWT 存储在 `wx.setStorageSync`，在请求头 `Authorization: Bearer` 传递
- 两套客户端统一后端 API，但认证传递方式不同

---

### 3.2 【高风险】Web 端扫码登录轮询方案存在安全问题

**问题**：`GET /api/v1/auth/wx-web-login-status` 轮询接口，如果轮询 token（uuid）被截获，攻击者可以抢先获取登录状态并拿到 JWT。文档没有提及：
- 轮询 uuid 的有效期
- 防止重放攻击的机制
- 确认登录后 uuid 是否立即失效

**建议**：参考微信官方的扫码登录规范，增加：

1. 二维码 uuid 有效期 5 分钟
2. 扫码确认后立即失效（一次性）
3. 登录状态只能查询一次（拿到 JWT 后 uuid 失效）

---

### 3.3 【中风险】对话内容加密后向量化矛盾

**问题**：文档要求"用户对话内容 AES-256 加密后存储"，同时又要对对话内容进行向量化（用于语义检索）。**加密内容无法向量化**，这两个需求是互相矛盾的。

**建议**：做出明确的设计决策：

- 方案A（推荐）：消息内容不加密存储，依赖数据库访问控制和传输加密保护，向量化正常工作

---

### 3.4 【低风险】内容审核时序问题

**问题**：对话流程是"保存用户消息 → 分析情绪 → 构建提示词 → 调用LLM"，内容审核没有明确在哪一步执行。如果审核是异步的，违规内容可能已经被 LLM 处理并返回了响应。

**建议**：内容审核必须在**调用 LLM 之前**同步执行，且需要控制审核失败时的降级策略（审核服务不可用时是放行还是拒绝）。

---

## 四、技术选型问题

### 4.1 【高风险】同时使用 JPA 和 MyBatis-Plus 引入不必要复杂度

**问题**：技术栈同时引入了 `Spring Data JPA` 和 `MyBatis-Plus`，两者功能高度重叠：
- 两套对象映射（Entity vs. POJO/DO）
- 两套事务管理理解成本
- 两套 repository 模式
- 对新入职开发者造成混乱

**建议**：二选一。对于这种包含复杂 JSON 查询、向量查询的业务，推荐**MyBatis-Plus**（更灵活的 SQL 控制）。

---

### 4.2 【中风险】WebSocket 与 SSE 混用，架构不一致

**问题**：文档在 API 设计中定义了：
- `POST /api/v1/conversations/{id}/messages/stream`（SSE 流式）
- WebSocket 实时通信

两套流式协议并存，但 `ChatService` 接口定义 `chatStream` 返回 `Flux<String>`（符合 SSE）。WebSocket 方案适合双向实时通信，SSE 适合单向服务端推送。对于聊天场景，**选一种即可**。

**建议**：

- 若已有 WebSocket：所有实时消息走 WebSocket，移除 SSE 端点

---

### 4.3 【中风险】向量 Embedding 服务依赖 OpenAI，违反数据本地化约束

**问题**：技术选型中"向量服务：OpenAI Embeddings"，但约束条件要求"所有数据存储在中国境内"。用户对话内容发送到 OpenAI API 进行向量化，涉及数据出境，**违反数据本地化要求**。

**建议**：使用国内可用的 Embedding 服务：

- 智谱AI的 Embedding API（`embedding-2`，1024维）
- 阿里云通义系列（`text-embedding-v2`）
- 或自托管 `bge-m3`（BAAI开源，支持中文，可部署在国内）

---

### 4.4 【低风险】Socket.io-client 与后端 Spring WebSocket 不兼容

**问题**：前端使用 `Socket.io-client`，但后端是 `Spring WebSocket`（原生 WebSocket 或 STOMP）。Socket.io 有自己的握手协议，与标准 WebSocket 不兼容，除非后端也使用 Socket.io 的 Java 服务端实现。

**建议**：前端改用原生 WebSocket API 或 `reconnecting-websocket`（带断线重连），与 Spring WebSocket 标准协议对接。

---

## 五、部署方案问题

### 5.1 【高风险】ECS 规格不足以支撑 pgvector

**问题**：数据库选型 `RDS PostgreSQL (2核4G)`，但启用了 pgvector 扩展。向量检索（ivfflat/hnsw）是计算密集型操作，1536维向量检索在大量用户下会导致 CPU 飙升。

同时，应用服务器 `ECS (2核4G × 2)` 配置，JVM 堆设置为 2G，已经几乎占满整个内存，OS 和其他进程（Spring Boot 本身的堆外内存、Metaspace）没有足够空间。

**建议**：
- 应用服务器：最少 4核8G，JVM 堆设置为 4G
- 数据库：最少 4核8G（支撑向量检索）
- 或者考虑 ECS 4核16G 单机部署 PostgreSQL（早期节省成本，避免 RDS 向量扩展限制）

---

### 5.2 【中风险】MVP 阶段不需要 ELK Stack

**问题**：监控方案包含 Prometheus + Grafana + ELK Stack。ELK（Elasticsearch + Logstash + Kibana）的运维成本极高，需要额外至少 8G 内存的机器，MVP 阶段100个种子用户完全不需要。

**建议**：

- MVP 阶段：SLF4J + Logback 写文件，阿里云 SLS（日志服务）采集，成本极低
- Prometheus + Grafana 也可以简化为阿里云 ARMS（无需自建）
- 待用户量上来后再引入 ELK

---

### 5.3 【中风险】SLB + 2个 ECS 方案与 Redis 会话设计冲突

**问题**：部署了 SLB 负载均衡 + 2个 ECS，但没有说明 WebSocket 的 sticky session 问题。WebSocket 是有状态连接，SLB 需要配置 IP Hash 或 Session 粘性，否则客户端心跳/消息可能路由到不同 ECS，导致断线。

**建议**：SLB 配置会话保持（Cookie 或 IP Hash），或者通过 Redis Pub/Sub 实现跨节点的 WebSocket 消息广播。

---

## 六、AI 成长引擎设计问题

### 6.1 【中风险】性格参数直接操作 Redis Hash，数据一致性存在风险

**问题**：成长引擎代码直接用 `redisTemplate.opsForHash().increment()` 更新 Redis，然后"定期同步到数据库"。这个设计存在：
- Redis 宕机或重启后，未同步的性格更新永久丢失
- "定期同步"的条件 `shouldSyncToDatabase()` 未定义（基于次数？时间？）
- 多实例部署时，两个 ECS 都在更新同一个 Redis key，可能产生并发竞争

**建议**：
1. 性格更新写入**数据库为准**，Redis 仅作缓存（更新时同时写 DB + 失效缓存）
2. 使用 `@Async` 线程池做异步写 DB，而非依赖定期同步
3. 分布式锁已经设计（`lock:ai:growth:{ai_pet_id}`），确保每次更新都走锁

---

### 6.2 【低风险】AI 性格参数缺乏范围约束

**问题**：性格参数是 `Double` 类型 0-1 范围，但成长引擎用 `increment` 累加，没有上下界的 clamp 逻辑。经过大量对话后，参数可能超过 1.0 或低于 0.0。

**建议**：每次更新后强制执行 `Math.clamp(value, 0.0, 1.0)`，且持久化时做校验。

---

## 七、工程可行性问题

### 7.1 【高风险】2个月内完成的风险评估

文档列出的功能清单：

| 功能 | 复杂度 | 预估工期 |
|------|--------|--------|
| 微信登录（小程序 + Web扫码） | 高 | 1.5周 |
| 八字计算引擎 | 高（历法算法） | 1周 |
| LLM 多模型适配器（含故障转移） | 高 | 1周 |
| 记忆系统（提取+向量化+检索） | 极高 | 2周 |
| 知识库+提示词构建 | 中 | 1周 |
| AI成长引擎 | 中 | 0.5周 |
| 内容审核集成 | 低 | 0.5周 |
| 前端（小程序 + Web） | 高 | 2周 |
| 测试+联调 | 高 | 1.5周 |
| **合计** | | **~11周** |

**2个月（8周）完成的概率极低**。

**建议**：重新划定 MVP 范围，推荐分两个阶段：

- **Alpha（6周）**：微信登录 + 基础对话 + LLM 接入 + 简单性格初始化 + 小程序端
- **Beta（4周）**：记忆系统 + AI成长 + 知识库 + Web 端 + 性能优化

---

## 八、遗漏的重要设计点

### 8.1 【高风险】没有幂等性设计

流式对话中，网络抖动可能导致客户端重试。重复的消息请求可能导致：
- LLM 被调用多次（成本浪费）
- 同一条消息被保存多次
- 记忆被重复提取

**建议**：客户端携带 `idempotency_key`（即 `message_id`），服务端去重。

### 8.2 【中风险】没有 LLM 调用成本控制

文档没有提到 LLM 调用的 Token 成本控制：
- 每次对话可能消耗 2000-4000 Token（提示词 + 记忆 + 知识 + 历史）
- 100个种子用户每天100条消息 = 每天 3000-4000 万 Token，成本可能超出预期
- 没有 Token 预算或用户级配额

**建议**：MVP 阶段设置每用户每日 Token 配额，提示词长度动态压缩（超过阈值时减少历史消息数）。

### 8.4 【低风险】开发环境与生产环境配置隔离方案未定义

文档没有说明 `application-dev.yml` / `application-prod.yml` 的配置管理，以及 API 密钥、数据库密码在 CI/CD 中如何安全传递。

---

## 九、优先级建议

按照风险等级，建议按以下顺序处理：

### 立即修复（开发前必须解决）
1. 消息表改为 PG 分区表，废弃手动冷热分离方案
3. 向量 Embedding 服务替换为国内服务（OpenAI 数据出境问题）
4. 前端 WebSocket 客户端改为原生 WebSocket，移除 Socket.io
5. 明确 JWT 在小程序端的传递方式

### 开发中关注（设计阶段处理）
6. 对话主链路异步化，提取记忆和 AI 成长改为异步执行
7. ORM 选型二选一，移除 JPA
8. AI 性格更新以数据库为主，Redis 为缓存，而非以 Redis 为主
9. 向量索引改为 hnsw

### 上线前验证（测试阶段处理）
11. SLB WebSocket sticky session 配置
12. ECS 规格评估和升级
13. 移除 ELK Stack，改用阿里云 SLS
14. 幂等性设计实现
15. Token 成本配额控制

---

## 十、架构亮点

以下设计值得保留和强化：

1. **模块化单体选型正确**：2个月 MVP 阶段，微服务是过度工程，模块化单体是最优解
2. **提示词构建系统设计清晰**：分步骤的提示词组装流程逻辑合理，易于迭代优化
3. **Redis 分布式锁设计前瞻**：`lock:ai:growth:{ai_pet_id}` 设计体现了对并发问题的预判
4. **LLM 多模型故障转移**：避免单点依赖，对国内 LLM 服务可用性至关重要
5. **记忆重要性衰减机制**：基于时间和频率的重要性管理是实用的工程方案
6. **API 版本化**：`/api/v1` 为未来 Breaking Change 留出空间

---

## 附录：问题统计汇总

| 风险等级 | 数量 | 主要分布 |
|---------|------|---------|
| 高风险 | 12 | 数据库4、安全4、架构1、技术选型2、部署1 |
| 中风险 | 12 | 数据库2、安全2、架构2、技术选型3、部署2、AI引擎1、遗漏2 |
| 低风险 | 6 | 数据库1、架构1、技术选型1、AI引擎1、安全1、遗漏1 |
| **合计** | **30** | |

---

*评审结束。建议在开发启动前召开架构评审会议，重点讨论第三节（安全）和第二节（数据库）的高风险问题，以及第七节的工期预估调整。*
