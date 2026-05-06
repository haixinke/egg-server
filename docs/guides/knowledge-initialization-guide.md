# 知识库数据初始化指南

## 问题诊断

您遇到的问题是：知识内容未加载到数据库中。

**原因**: 我们创建了所有的代码和数据文件，但没有实际执行初始化过程。

## 解决方案

### 前置条件检查

1. **确保PostgreSQL服务正在运行**

   ```bash
   # 方式1: 使用Homebrew启动
   brew services start postgresql@15
   # 或
   brew services start postgresql

   # 方式2: 如果使用Docker
   docker run -d \
     --name ai-companion-postgres \
     -e POSTGRES_PASSWORD=arch_pass \
     -e POSTGRES_DB=ai_companion \
     -p 5432:5432 \
     postgres:15

   # 验证服务状态
   /opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion -c "SELECT version();"
   ```

2. **确保数据库表已创建**

   ```bash
   /opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion \
     -f application/src/test/resources/sql/01-init-database.sql
   ```

### 知识库初始化方法（三选一）

#### 方法1: 自动初始化（推荐）✅

应用启动时会自动检测并初始化知识库。

**配置**: 已在 `api/src/main/resources/application.yml` 中配置
```yaml
knowledge:
  data-path: data/knowledge
  auto-init:
    enabled: true  # 默认启用
    async: false   # 同步执行，确保启动后数据可用
```

**执行**:
```bash
cd ai-companion-backend/api
mvn spring-boot:run
```

**预期输出**:
```
========================================
AI情感陪伴产品启动成功！
========================================
...
开始同步初始化知识库...
加载知识数据文件: data/knowledge/emotional-psychology.json
加载知识数据文件: data/knowledge/life-philosophy.json
加载知识数据文件: data/knowledge/bazi-five-elements.json
知识库初始化完成：成功 65 条，失败 0 条
知识库初始化完成，耗时: XXX ms
```

#### 方法2: REST API手动初始化

如果自动初始化被禁用或失败，可以通过API手动触发。

**执行**:
```bash
# 确保应用正在运行
curl -X POST http://localhost:8080/api/v1/knowledge/init

# 查询状态
curl http://localhost:8080/api/v1/knowledge/status

# 测试搜索（验证数据）
curl "http://localhost:8080/api/v1/knowledge/search?query=焦虑&topK=5"
```

**预期响应**:
```json
{
  "success": true,
  "message": "知识库初始化成功",
  "count": 65,
  "duration": 12345
}
```

#### 方法3: 运行测试初始化

通过集成测试手动触发初始化。

**执行**:
```bash
cd ai-companion-backend/application
mvn test -Dtest=KnowledgeManualInitTest#manualInitializeKnowledge \
  -Dspring.profiles.active=test-integration
```

### 验证初始化结果

```bash
# 1. 检查数据总量（应该返回 65 条）
/opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion \
  -c "SELECT COUNT(*) as total_count FROM t_knowledge;"

# 2. 检查各类别数量（每个类别约 20-22 条）
/opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion \
  -c "SELECT category, COUNT(*) FROM t_knowledge GROUP BY category;"

# 3. 查看示例数据
/opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion \
  -c "SELECT id, category, title, LEFT(content, 50) as preview FROM t_knowledge LIMIT 5;"

# 4. 验证向量索引
/opt/homebrew/opt/libpq/bin/psql -h localhost -U postgres -d ai_companion \
  -c "SELECT indexname FROM pg_indexes WHERE tablename = 't_knowledge';"
```

### 预期结果

| 类别 | 数量 | 说明 |
|------|------|------|
| psychology | 22 | 情感心理学知识 |
| philosophy | 22 | 生活哲学知识 |
| bazi | 21 | 八字五行知识 |
| **总计** | **65** | **全部知识条目** |

### 常见问题

**Q1: 提示 "知识库已初始化，跳过加载"**
- **原因**: 数据库中已有知识数据
- **解决**: 如果需要重新初始化，先清空表：
  ```sql
  TRUNCATE TABLE t_knowledge CASCADE;
  ```

**Q2: 初始化失败 - "Embedding API调用失败"**
- **原因**: 智谱AI API Key无效或网络问题
- **解决**:
  1. 检查 `.env` 文件中的 `ZHIPUAI_API_KEY`
  2. 验证API Key是否有效
  3. 检查网络连接

**Q3: 初始化失败 - "知识数据文件不存在"**
- **原因**: `data/knowledge` 路径不正确
- **解决**:
  1. 确认文件存在：`ls -la data/knowledge/*.json`
  2. 使用绝对路径配置：
     ```yaml
     knowledge:
       data-path: /Users/minwang/codes/projects/ai-companion/data/knowledge
     ```

**Q4: 部分知识加载失败**
- **原因**: 个别数据格式问题或API限制
- **解决**:
  1. 查看应用日志中的错误详情
  2. 失败的知识条目会被跳过，不影响其他数据
  3. 成功数量 + 失败数量 = 总数量（65）

### 下一步

初始化成功后，您可以：

1. **测试知识检索**
   ```bash
   curl "http://localhost:8080/api/v1/knowledge/search?query=我感到很焦虑&topK=3"
   ```

2. **测试对话API**（知识会被自动注入提示词）
   ```bash
   curl -X POST http://localhost:8080/api/v1/chat/send \
     -H "Content-Type: application/json" \
     -d '{"aiPetId": 1, "content": "最近工作压力很大，有点焦虑"}'
   ```

3. **查看完整提示词**（包含知识上下文）
   - 检查日志输出中的 `SystemPrompt` 构建过程

## 文件清单

| 文件路径 | 说明 | 状态 |
|---------|------|------|
| `data/knowledge/*.json` | 知识数据文件（65条） | ✅ 已创建 |
| `application/.../KnowledgeInitService.java` | 初始化服务接口 | ✅ 已实现 |
| `application/.../KnowledgeInitServiceImpl.java` | 初始化服务实现 | ✅ 已实现 |
| `application/.../KnowledgeDataLoader.java` | JSON数据加载器 | ✅ 已实现 |
| `application/.../KnowledgeInitializer.java` | 自动初始化运行器 | ✅ 已实现 |
| `api/.../KnowledgeController.java` | REST API接口 | ✅ 已实现 |
| `application/.../KnowledgeConfig.java` | 配置属性类 | ✅ 已实现 |
| `sql/check-knowledge-status.sql` | 状态检查脚本 | ✅ 已创建 |

## 技术细节

- **数据格式**: JSON数组，每条知识包含 category, title, content, tags, reference
- **向量化**: 使用智谱AI Embedding API（1536维向量）
- **存储**: PostgreSQL + pgvector扩展（HNSW索引）
- **幂等性**: 重复执行不会重复插入
- **错误隔离**: 单条失败不影响整体初始化

---

**最后更新**: 2026-03-25
**维护者**: AI Companion Team
