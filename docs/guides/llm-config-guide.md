# LLM配置说明文档

## 当前配置方式

### 1. 配置文件位置

LLM相关配置目前存储在以下YAML配置文件中：

- **主配置**: `ai-companion-backend/api/src/main/resources/application.yml`
- **开发环境配置**: `ai-companion-backend/api/src/main/resources/application-dev.yml`

### 2. 环境变量

在项目根目录的 `.env` 文件中配置API密钥：

```bash
# 智谱AI API Key（推荐）
ZHIPU_API_KEY=your_api_key_here

# 或使用别名（向后兼容）
ZHIPUAI_API_KEY=your_api_key_here
```

### 3. LLM配置结构

```yaml
# LLM配置（默认使用智谱AI）
llm:
  zhipu:
    api-key: ${ZHIPU_API_KEY:${ZHIPUAI_API_KEY:}}
    api-url: https://open.bigmodel.cn/api/paas/v4/chat/completions
    model: glm-4.5-air
    timeout: 30
    max-retries: 3

# Embedding配置（默认使用智谱AI）
embedding:
  zhipu:
    api-key: ${ZHIPU_API_KEY:${ZHIPUAI_API_KEY:}}
    api-url: https://open.bigmodel.cn/api/paas/v4/embeddings
    model: embedding-3
    timeout: 30
    max-retries: 3
```

## 默认LLM提供商

### 智谱AI (GLM)

- **Chat模型**: `glm-4.5-air`（主配置），开发环境使用 `glm-4-flash`
  - `glm-4`: 通用能力最强
  - `glm-4-plus`: 增强版
  - `glm-4-air`: 轻量版，平衡性能和成本
  - `glm-4-flash`: 快速响应版，适合开发测试

- **Embedding模型**: `embedding-3`
  - `embedding-2`: 1024维向量（已停产，但现有数据仍使用）
  - `embedding-3`: 1024维向量（推荐）

## 配置说明

### 模型选择建议

| 使用场景 | 推荐模型 | 说明 |
|---------|---------|------|
| 生产环境-通用对话 | `glm-4.5-air` | 性价比高，平衡质量和成本 |
| 生产环境-复杂推理 | `glm-4` 或 `glm-4-plus` | 质量更高，成本稍高 |
| 开发/测试环境 | `glm-4-flash` | 响应快，成本低，适合调试 |
| 向量嵌入 | `embedding-3` | 1024维，语义表示能力强 |

### 开发环境 vs 生产环境

**开发环境** (`application-dev.yml`):
- 使用 `glm-4-flash` 快速迭代
- 超时时间设置为60秒（方便调试）
- 禁用LLM自动提取记忆（节省API调用）

**生产环境** (`application.yml`):
- 使用 `glm-4.5-air` 平衡性能和成本
- 超时时间30秒
- 启用所有智能功能

## 后续迁移计划

### 阶段1: 当前状态 (MVP阶段)
- ✅ 配置存储在YAML文件中
- ✅ 环境变量管理API密钥
- ✅ 单一LLM提供商（智谱AI）

### 阶段2: 功能稳定后
- 📋 将LLM配置迁移到数据库 `t_llm_config` 表
- 📋 支持多LLM提供商配置
- 📋 支持动态切换LLM（无需重启服务）
- 📋 支持主备LLM切换（主LLM失败时自动切换备用）

### 阶段3: 高级功能
- 📋 基于对话类型选择不同LLM
- 📋 A/B测试不同LLM效果
- 📋 LLM成本控制和配额管理
- 📋 LLM调用监控和统计

## 数据库表设计（未来）

```sql
-- LLM配置表（未来实现）
CREATE TABLE t_llm_config (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,        -- 提供商：zhipu, openai, moonshot等
    model_type VARCHAR(20) NOT NULL,      -- 模型类型：chat, embedding
    model_name VARCHAR(100) NOT NULL,     -- 模型名称：glm-4, gpt-4o等
    api_key_encrypted TEXT NOT NULL,      -- 加密后的API密钥
    api_url VARCHAR(255),                 -- API地址
    timeout INT DEFAULT 30,               -- 超时时间（秒）
    max_retries INT DEFAULT 3,            -- 最大重试次数
    is_primary BOOLEAN DEFAULT false,     -- 是否为主LLM
    is_enabled BOOLEAN DEFAULT true,      -- 是否启用
    priority INT DEFAULT 0,               -- 优先级（用于主备切换）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建索引
CREATE INDEX idx_llm_provider_type ON t_llm_config(provider, model_type);
CREATE INDEX idx_llm_primary ON t_llm_config(is_primary) WHERE is_primary = true;
```

## API密钥安全

### 当前安全措施
1. API密钥通过环境变量配置，不硬编码在代码中
2. 使用AES-256-GCM加密存储敏感配置（未来数据库存储时）
3. `.env` 文件不提交到Git仓库（已在`.gitignore`中）

### 生产环境建议
1. 使用密钥管理服务（如阿里云KMS、AWS Secrets Manager）
2. 定期轮换API密钥
3. 为不同环境使用不同的API密钥
4. 监控API调用量和异常

## 故障转移机制

### 当前实现
```java
// 单一LLM，失败后抛出异常
// 在 LlmService 中实现重试逻辑
```

### 未来实现
```java
// 主LLM失败后自动切换到备用LLM
if (primaryLlm.isAvailable()) {
    return primaryLlm.chat(messages);
} else if (backupLlm != null && backupLlm.isAvailable()) {
    log.warn("主LLM不可用，切换到备用LLM");
    return backupLlm.chat(messages);
} else {
    throw new LlmException("所有LLM服务均不可用");
}
```

## 监控指标

### 关键指标
- LLM调用成功率
- LLM响应时间（P50, P95, P99）
- Token消耗量
- API错误率和类型
- 成本追踪

### 查看方式
1. 应用日志：`com.aicompanion.application.service.llm` 包
2. Actuator Metrics: `/actuator/metrics/llm.*`
3. Prometheus Dashboard（未来）

## 配置验证

### 验证API密钥是否配置

```bash
# 检查环境变量
echo $ZHIPU_API_KEY

# 或在应用启动日志中查看
# 搜索 "ZhipuEmbeddingProvider" 或 "ZhipuLlmProvider"
```

### 测试LLM连接

```bash
# 启动应用后，查看日志
# 正常启动会看到：
# "智谱AI Embedding服务初始化成功"
# "智谱AI LLM服务初始化成功"
```

## 相关文件

- **LLM服务实现**: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/`
- **Embedding服务**: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/`
- **配置类**: `ai-companion-backend/application/src/main/java/com/aicompanion/application/config/`
- **环境配置**: `ai-companion-backend/api/src/main/resources/application*.yml`
- **本地环境变量**: `.env`

## 参考链接

- [智谱AI API文档](https://open.bigmodel.cn/dev/api)
- [智谱AI模型列表](https://open.bigmodel.cn/models)
- [智谱AI价格说明](https://open.bigmodel.cn/pricing)
