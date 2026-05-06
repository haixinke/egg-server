# 豆包大模型集成设计

> 日期：2026-04-03
> 状态：待实现
> 关联：无

## 背景

当前系统使用智谱AI（对话 + Embedding）和通义千问（@Primary 对话模型）作为 LLM 提供商。为降低成本、提升中文对话体验，将三个核心场景全部切换到豆包大模型。

## 目标

1. **AI 聊天**：使用 `doubao-pro-32k` 作为主力对话模型
2. **情绪分析**：使用 `doubao-lite-32k` 作为情绪分析模型
3. **Embedding**：使用 `doubao-embedding-large-text-250515` 作为向量计算模型

## 决策

- **接入方式**：OpenAI 兼容 API（WebClient 直接调用，不引入火山方舟 SDK）
- **角色**：全部替换为豆包（作为 @Primary，智谱/通义降为备用）
- **向量维度**：接受维度变更，统一为 1024 维

## 模型选型

| 场景 | 模型 | API 端点 | 价格（元/百万 tokens） |
|------|------|---------|----------------------|
| AI 聊天 | `doubao-pro-32k` | `https://ark.cn-beijing.volces.com/api/v3/chat/completions` | 输入 0.8 / 输出 2.0 |
| 情绪分析 | `doubao-lite-32k` | 同上 | 输入 0.3 / 输出 0.6 |
| Embedding | `doubao-embedding-large-text-250515` | `https://ark.cn-beijing.volces.com/api/v3/embeddings` | ~0.07 |

认证方式：Bearer Token（火山方舟 API Key）

## 配置结构

### application.yml

```yaml
# 豆包 LLM 配置
llm:
  doubao:
    api-key: ${DOUBAO_API_KEY:}
    api-url: https://ark.cn-beijing.volces.com/api/v3/chat/completions
    chat-model: doubao-pro-32k
    emotion-model: doubao-lite-32k
    temperature: 0.7
    max-tokens: 1024
    top-p: 0.9
    timeout: 30

# 豆包 Embedding 配置
embedding:
  doubao:
    api-key: ${DOUBAO_API_KEY:}
    api-url: https://ark.cn-beijing.volces.com/api/v3/embeddings
    model: doubao-embedding-large-text-250515
    dimensions: 1024
```

### 情绪分析配置（增加 doubao 选项，不覆盖现有 zhipu）

```yaml
emotion:
  analyzer-type: hybrid
  llm:
    provider: doubao              # 情绪分析使用的 LLM 提供商（zhipu | doubao）
    zhipu:
      model: glm-4-flash
      temperature: 0.1
      max-tokens: 200
      timeout-ms: 1500
    doubao:
      model: doubao-lite-32k
      temperature: 0.1
      max-tokens: 200
      timeout-ms: 1500
    fallback-confidence-threshold: 0.3
```

## 新增文件

### DoubaoLLMProvider.java

- 路径：`application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java`
- 实现 `LLMProvider` 接口，标注 `@Component("doubaoLLMProvider")` + `@Primary`
- 复用 QwenLLMProvider 的 WebClient + Jackson 模式（OpenAI 兼容协议）
- 两个 Bean：`doubaoChatProvider`（pro-32k）和 `doubaoEmotionProvider`（lite-32k），通过 `@Qualifier` 区分
- `chatStream()` 抛 `UnsupportedOperationException`（与现有保持一致）

### DoubaoEmbeddingProvider.java

- 路径：`application/src/main/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProvider.java`
- 实现 `EmbeddingService` 接口，标注 `@Component` + `@Primary`
- 使用 WebClient 调用 OpenAI 兼容 Embedding API
- 维度：1024

## 文件变更清单

| 操作 | 文件 | 说明 |
|------|------|------|
| **新增** | `DoubaoLLMProvider.java` | 豆包聊天 Provider（@Primary） |
| **新增** | `DoubaoEmbeddingProvider.java` | 豆包 Embedding Provider（@Primary） |
| **修改** | `QwenLLMProvider.java` | 移除 `@Primary` 标注 |
| **修改** | `ZhipuEmbeddingProvider.java` | 移除 `@Primary`（如有） |
| **修改** | `LLMFactory.java` | `createProvider()` 增加 `"doubao"` 分支 + 内部 `DoubaoDynamicProvider` 实现 |
| **修改** | `EmotionAnalysisProperties.java` | 增加 provider、doubao 嵌套配置 |
| **修改** | `LLMEmotionAnalyzer.java` | 通过 LLMFactory 按 provider 名获取 LLM |
| **修改** | `application.yml` | 增加豆包 LLM 和 Embedding 配置段 |
| **修改** | `02-init-llm-config.sql` | 增加豆包初始配置数据 |
| **修改** | `01-init-database.sql` | pgvector 列维度 1536 → 1024 |

## 数据库变更

### t_llm_config 初始数据

| provider | model_name | priority | is_primary | 说明 |
|----------|-----------|----------|------------|------|
| doubao | doubao-pro-32k | 5 | true | 新增，主配置 |
| doubao | doubao-lite-32k | 15 | false | 新增，情绪分析用 |
| zhipu | glm-4-air | 10 | false | 保留，降为备用 |
| kimi | moonshot-v1-8k | 20 | false | 不变 |
| qwen | qwen-turbo | 30 | false | 不变 |

### pgvector 维度修复

```sql
ALTER TABLE t_memory ALTER COLUMN vector_embedding TYPE vector(1024);
ALTER TABLE t_knowledge ALTER COLUMN vector_embedding TYPE vector(1024);
```

同步更新 `01-init-database.sql` DDL。

## LLMFactory 集成

`createProvider()` 增加 `"doubao"` 分支，内部新增 `DoubaoDynamicProvider` 私有静态类。该类使用 WebClient 调用火山方舟 API，从 `LlmConfig` 获取 API Key 和 model，是真正的 API 调用实现（非硬编码占位）。

## 情绪分析改造

- `LLMEmotionAnalyzer` 注入 `LLMFactory` 替代直接注入 `LLMProvider`
- 根据 `emotion.llm.provider` 配置，通过 `LLMFactory.getProvider("doubao")` 获取 Provider
- 构造 `LLMRequest` 时使用情绪分析专属参数（低 temperature、短 maxTokens、短 timeout）
- 同步/异步分析链路不变

## @Primary 切换

- `DoubaoLLMProvider` → `@Primary`（对话默认走豆包）
- `DoubaoEmbeddingProvider` → `@Primary`（Embedding 默认走豆包）
- `QwenLLMProvider` → 移除 `@Primary`
- `ZhipuEmbeddingProvider` → 移除 `@Primary`

## 风险

- **低**：OpenAI 兼容协议已是成熟模式，QwenLLMProvider 已验证可行
- **低**：pgvector 维度修复在 MVP 阶段影响可控
- **中**：DoubaoDynamicProvider 内部类与外部 DoubaoLLMProvider 存在代码重复，但保持与现有模式一致，后续迭代可重构
