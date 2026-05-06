# 知识库模块使用指南

**版本**：v1.0
**更新日期**：2026-03-25
**模块状态**：✅ 已完成

---

## 目录

1. [概述](#概述)
2. [知识库初始化](#知识库初始化)
3. [知识检索 API](#知识检索-api)
4. [知识注入到提示词](#知识注入到提示词)
5. [添加新知识](#添加新知识)
6. [常见问题](#常见问题)

---

## 概述

知识库模块为 AI 情感陪伴系统提供结构化的专业知识，包括：

- **情感心理学**：情绪管理、同理心、压力应对
- **生活哲学**：正念、感恩、韧性、人生意义
- **八字五行**：五行性格特质、元素相互作用

### 技术特性

- ✅ **向量相似度搜索**：使用 pgvector 进行语义匹配
- ✅ **混合检索**：支持向量、分类、标签组合查询
- ✅ **动态注入**：Top 3 相关知识自动注入到提示词
- ✅ **高性能**：hnsw 索引，P95 < 100ms

---

## 知识库初始化

### 方式1：通过 SQL 脚本初始化（推荐）

```bash
# 1. 执行初始化脚本
psql -h localhost -U postgres -d ai_companion -f sql/init-knowledge.sql

# 2. 检查数据加载状态
psql -h localhost -U postgres -d ai_companion -f sql/check-knowledge-status.sql
```

### 方式2：通过应用启动自动初始化

```bash
# 启动应用，ApplicationRunner 会自动加载知识数据
cd ai-companion-backend
mvn spring-boot:run -pl application
```

### 方式3：通过 API 手动触发

```bash
# 如果需要重新初始化，调用内部服务
# 注意：此端点仅供管理使用，需要管理员权限
```

### 验证初始化成功

```sql
-- 查看知识库统计
SELECT
    category,
    COUNT(*) as count,
    COUNT(CASE WHEN vector_embedding IS NOT NULL THEN 1 END) as with_embedding
FROM t_knowledge
GROUP BY category
ORDER BY category;

-- 预期结果：
-- psychology    |    20+ |    20+
-- philosophy    |    20+ |    20+
-- bazi         |    20+ |    20+
```

---

## 知识检索 API

### 1. 基础向量搜索

**端点**：`POST /api/v1/knowledge/search`

**请求示例**：

```json
{
  "query": "如何缓解焦虑情绪",
  "topK": 3
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "results": [
      {
        "id": 1,
        "category": "psychology",
        "subcategory": "anxiety_management",
        "title": "焦虑应对策略",
        "content": "焦虑是常见的情绪反应。应对焦虑的有效方法包括...",
        "tags": ["anxiety", "coping", "psychology"],
        "reference": "来源：心理学今日",
        "createdAt": "2024-01-01T12:00:00"
      }
    ],
    "total": 3,
    "topK": 3
  }
}
```

### 2. 分类过滤搜索

```json
{
  "query": "情绪管理技巧",
  "category": "psychology",
  "topK": 5
}
```

### 3. 标签过滤搜索

```json
{
  "query": "正念冥想",
  "tags": "mindfulness,meditation",
  "topK": 3
}
```

### 4. 组合搜索

```json
{
  "query": "水元素性格",
  "category": "bazi",
  "tags": "water,personality",
  "topK": 2
}
```

### 参数说明

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| query | String | ✅ | - | 查询文本（最多500字符） |
| category | String | ❌ | - | 知识分类（psychology/philosophy/bazi） |
| tags | String | ❌ | - | 标签过滤（逗号分隔，如 "tag1,tag2"） |
| topK | Integer | ❌ | 5 | 返回结果数量（1-20） |

### 认证

所有 API 请求需要 JWT 认证：

```bash
curl -X POST http://localhost:8080/api/v1/knowledge/search \
  -H "Authorization: Bearer <your_jwt_token>" \
  -H "Content-Type: application/json" \
  -d '{"query": "如何缓解焦虑", "topK": 3}'
```

---

## 知识注入到提示词

### 自动注入机制

知识上下文会自动注入到 AI 的提示词中，无需手动调用。

### 提示词结构

```
1. 系统提示词（固定）
2. AI性格特质（动态）
3. 记忆上下文（动态）
4. [相关知识] ← 知识库自动注入
   1. [情感心理学] 焦虑应对: ...
   2. [生活哲学] 正念减压: ...
   3. [八字五行] 水元素特质: ...
5. 对话历史（动态）
6. 当前消息（动态）
```

### 注入控制

- **Top 3**：自动注入最相关的 3 条知识
- **Token 控制**：如果提示词过长，减少知识数量
- **相关性阈值**：只注入相似度达到阈值的知识

### 验证知识注入

```bash
# 查看完整提示词（用于调试）
# 在日志中搜索 "完整提示词长度" 或 "相关知识"
```

---

## 添加新知识

### 方式1：通过 SQL 插入（推荐用于批量导入）

```sql
INSERT INTO t_knowledge (category, subcategory, title, content, tags, reference)
VALUES (
    'psychology',
    'emotional_support',
    '积极倾听技巧',
    '积极倾听包括全神贯注地听对方说话，通过肢体语言和简短回应表达关注...',
    ARRAY['empathy', 'listening', 'communication'],
    '来源：心理学咨询技术'
);

-- 向量嵌入会自动生成（通过 EmbeddingService）
```

### 方式2：通过 API（单个添加）

```bash
# 注意：此端点需要管理员权限，当前版本未实现
# 计划在后续版本中添加知识管理 API
```

### 知识条目要求

1. **内容质量**：
   - 内容长度：50-500 字符
   - 专业准确：基于心理学、哲学或八字理论
   - 实用性强：提供可操作的建议

2. **必需字段**：
   - `category`：知识分类（必填）
   - `content`：知识内容（必填）
   - `tags`：至少一个标签

3. **标签规范**：
   - 使用小写英文
   - 语义明确（如 "anxiety", "empathy", "mindfulness"）
   - 每个知识 2-5 个标签

---

## 常见问题

### Q1: 知识库为空怎么办？

**A**: 执行以下步骤：

```bash
# 1. 检查知识库状态
psql -h localhost -U postgres -d ai_companion -c "SELECT COUNT(*) FROM t_knowledge;"

# 2. 如果为空，执行初始化脚本
psql -h localhost -U postgres -d ai_companion -f sql/init-knowledge.sql

# 3. 重启应用以触发向量嵌入生成
mvn spring-boot:run -pl application
```

### Q2: 向量搜索返回空结果？

**A**: 可能的原因和解决方案：

1. **知识库为空**：参考 Q1
2. **查询文本不相关**：尝试更通用的查询
3. **向量嵌入未生成**：检查 `vector_embedding` 字段是否为 NULL

```sql
-- 检查向量嵌入状态
SELECT
    id,
    title,
    CASE WHEN vector_embedding IS NULL THEN 'NULL' ELSE 'EXISTS' END as has_embedding
FROM t_knowledge
LIMIT 10;
```

### Q3: 如何更新知识库内容？

**A**:

1. **单个更新**：通过 SQL UPDATE 语句
2. **批量更新**：准备新的数据文件，清空表后重新导入
3. **向量重建**：更新内容后需要重新生成向量嵌入

```sql
-- 更新知识内容
UPDATE t_knowledge
SET content = '新的知识内容...'
WHERE id = 1;

-- 重建向量嵌入（需要调用应用服务）
-- 或者删除记录后重新插入，让系统自动生成向量
```

### Q4: 知识检索性能慢？

**A**: 优化建议：

1. **检查索引**：确保 hnsw 索引已创建
2. **减少 topK**：降低返回结果数量
3. **添加分类过滤**：缩小搜索范围
4. **监控数据库**：检查 PostgreSQL 性能

```sql
-- 检查索引
EXPLAIN ANALYZE
SELECT * FROM t_knowledge
WHERE vector_embedding IS NOT NULL
ORDER BY vector_embedding <=> '[...]'::vector
LIMIT 5;
```

### Q5: 如何添加新的知识分类？

**A**:

1. 在 `knowledge` 表中添加新的 `category` 值
2. 更新 `KnowledgeRetrievalService` 中的验证逻辑
3. 准备该分类的知识数据（至少 20 条）
4. 更新 API 文档和用户指南

### Q6: 知识库占用多少存储空间？

**A**:

- **每条知识**：约 1-2 KB（文本 + 元数据）
- **向量嵌入**：1024 维 × 4 字节 = 4 KB
- **60 条知识**：约 240 KB（向量）+ 120 KB（文本）= 360 KB
- **索引开销**：hnsw 索引约 2-3 倍向量大小

**总计**：约 1-2 MB（对于 60-100 条知识）

---

## 相关文档

- [API 文档](http://localhost:8080/swagger-ui.html) - Swagger UI
- [数据库架构](../superpowers/specs/2026-03-23-ai-companion-mvp-architecture-v2.md) - 完整架构设计
- [任务清单](./task-list.md) - 开发进度追踪

---

## 更新日志

### v1.0 (2026-03-25)
- ✅ 完成知识库模块基础功能
- ✅ 实现向量相似度搜索
- ✅ 集成到提示词构建系统
- ✅ 添加 REST API
- ✅ 完成单元测试和集成测试
