## ADDED Requirements

### Requirement: 手动添加记忆
系统 SHALL 提供 `POST /api/v1/ai-pets/{id}/memories` 接口，允许用户手动为AI宠物添加记忆条目，并自动生成向量嵌入。

#### Scenario: 添加事实类记忆
- **WHEN** 请求 POST /api/v1/ai-pets/1/memories，body 包含 memoryType="fact"、subject="工作"、content="用户在互联网公司做产品经理"、importance=0.8
- **THEN** 系统创建记忆条目，生成向量嵌入，返回 HTTP 200，响应体包含新创建的 MemoryVO（id、memoryType、subject、content、importance、createdAt）

#### Scenario: 添加情感类记忆
- **WHEN** 请求 body 包含 memoryType="emotion"、subject="失恋"、content="用户刚经历了一次分手，情绪低落"
- **THEN** 系统创建 emotion 类型的记忆条目并返回

#### Scenario: 添加事件类记忆
- **WHEN** 请求 body 包含 memoryType="event"、subject="升职"、content="用户今天升职为高级产品经理"
- **THEN** 系统创建 event 类型的记忆条目并返回

#### Scenario: 无效的记忆类型
- **WHEN** 请求 body 包含 memoryType="invalid_type"
- **THEN** 系统返回 HTTP 400，code=400，message 包含有效的记忆类型说明（fact/emotion/event）

#### Scenario: 宠物不属于当前用户
- **WHEN** 请求的宠物ID不属于当前用户
- **THEN** 系统返回 HTTP 403

#### Scenario: 向量嵌入生成失败
- **WHEN** EmbeddingService 调用失败
- **THEN** 系统仍保存记忆条目（文本内容），vectorEmbedding 字段为 null，返回 HTTP 200
