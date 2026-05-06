# LLM配置重构设计文档

**日期**: 2026-04-10
**作者**: AI Companion Team
**状态**: 设计阶段

---

## 一、概述

### 1.1 目标

移除LLM初始化对PostgreSQL数据库（`t_llm_config`表）的依赖，改为完全依赖YML配置文件。通过Spring Boot `@ConfigurationProperties`实现类型安全的配置管理，同时保留故障转移能力和监控功能。

### 1.2 背景

当前系统混合使用数据库配置和静态Provider：
- 数据库表 `t_llm_config` 存储动态配置
- `LlmConfigService` 从数据库读取并解密配置
- `LLMFactory` 同时支持数据库配置和Spring注入的静态Provider

这种架构存在以下问题：
- 配置分散在数据库和YML中，维护复杂
- 启动时依赖数据库连接
- 配置变更需要数据库操作，不符合云原生实践

### 1.3 解决方案

采用方案2：配置属性驱动方案，使用Spring Boot `@ConfigurationProperties`实现：
- 所有配置集中在YML文件
- 类型安全的配置访问
- 支持配置校验
- 保留故障转移和监控能力

---

## 二、架构设计

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────┐
│                    Spring Boot App                      │
├─────────────────────────────────────────────────────────┤
│  Service Layer                                          │
│  ┌──────────────────────────────────────────────────┐  │
│  │ MessageServiceImpl                               │  │
│  │ EmotionAnalysisService                           │  │
│  │ MemoryExtractionService                          │  │
│  └───────────────┬──────────────────────────────────┘  │
│                  │ inject                               │
│  ┌───────────────▼──────────────────────────────────┐  │
│  │ LLMProviderManager (新组件)                       │  │
│  │ - 根据场景选择Provider                            │  │
│  │ - 处理故障转移                                    │  │
│  │ - 监控和日志                                      │  │
│  └───────────────┬──────────────────────────────────┘  │
│                  │                                      │
│  ┌───────────────▼──────────────────────────────────┐  │
│  │ LLMProviderFactory (重构)                         │  │
│  │ - 从LlmProperties创建Provider实例                 │  │
│  │ - 管理Provider缓存                                │  │
│  └───────────────┬──────────────────────────────────┘  │
│                  │                                      │
│  ┌───────────────▼──────────────────────────────────┐  │
│  │ LLMProvider Implementations                       │  │
│  │ ZhipuLLMProvider | DoubaoLLMProvider | ...       │  │
│  └──────────────────────────────────────────────────┘  │
├─────────────────────────────────────────────────────────┤
│  Configuration Layer                                    │
│  ┌──────────────────────────────────────────────────┐  │
│  │ LlmProperties (@ConfigurationProperties)          │  │
│  │ - 绑定YML配置                                     │  │
│  │ - 配置校验                                        │  │
│  └──────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
```

### 2.2 核心组件

| 组件 | 职责 | 文件路径 |
|------|------|----------|
| `LlmProperties` | LLM配置属性类 | `infrastructure/config/LlmProperties.java` |
| `EmbeddingProperties` | Embedding配置属性类 | `infrastructure/config/EmbeddingProperties.java` |
| `AiModelProperties` | AI模型配置统一管理 | `infrastructure/config/AiModelProperties.java` |
| `LLMProviderManager` | 根据场景选择Provider，处理故障转移 | `application/service/llm/LLMProviderManager.java` |
| `LLMProviderFactory` | 从配置创建Provider实例 | `application/service/llm/LLMProviderFactory.java` |
| `EmbeddingProviderManager` | Embedding Provider管理 | `application/service/embedding/EmbeddingProviderManager.java` |
| `LLMMetrics` | 监控指标收集 | `application/service/monitor/LLMMetrics.java` |
| `LLMHealthIndicator` | 健康检查 | `infrastructure/health/LLMHealthIndicator.java` |

---

## 三、配置设计

### 3.1 YML配置结构

```yaml
llm:
  # 主供应商
  primary: doubao

  # 备用供应商列表（按优先级排序）
  fallback:
    - zhipu
    - qwen

  # 超时配置
  timeout:
    connect: 5000   # 连接超时（毫秒）
    read: 30000     # 读取超时（毫秒）

  # 故障转移配置
  failure-handling:
    max-retries: 3           # 最大重试次数
    retry-delay: 1000        # 重试延迟（毫秒）
    log-failures: true       # 记录失败日志

  # 供应商配置
  providers:
    doubao:
      api-key: ${DOUBAO_API_KEY:}
      api-url: https://ark.cn-beijing.volces.com/api/v3/chat/completions
      models:
        chat: ep-20260404113842-xwxf5
        emotion: ep-20260404113842-xwxf5
        memory: ep-20260405111037-6gkgs
      temperature: 0.7
      max-tokens: 1024
      top-p: 0.9

    zhipu:
      api-key: ${ZHIPU_API_KEY:}
      api-url: https://open.bigmodel.cn/api/paas/v4/chat/completions
      models:
        chat: glm-4-air
        emotion: glm-4-flash
        memory: glm-4-air
      timeout: 30
      max-retries: 3

    qwen:
      api-key: ${DASHSCOPE_API_KEY:}
      api-url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
      models:
        chat: qwen-turbo
        emotion: qwen-turbo
        memory: qwen-turbo
      temperature: 0.7
      max-tokens: 1024

# Embedding配置（独立部分）
embedding:
  # 主供应商
  primary: zhipu

  # 备用供应商
  fallback:
    - doubao

  # 超时配置
  timeout:
    connect: 5000
    read: 30000

  # 故障转移配置
  failure-handling:
    max-retries: 2
    retry-delay: 1000
    log-failures: true

  # 供应商配置
  providers:
    zhipu:
      api-key: ${ZHIPU_API_KEY:}
      api-url: https://open.bigmodel.cn/api/paas/v4/embeddings
      model: embedding-3
      batch-size: 100
      max-tokens: 8192

    doubao:
      api-key: ${DOUBAO_API_KEY:}
      api-url: https://ark.cn-beijing.volces.com/api/v3/embeddings/multimodal
      model: ep-20260405111037-6gkgs
      batch-size: 50
      max-tokens: 2048
```

### 3.2 配置校验规则

| 配置项 | 校验规则 | 说明 |
|--------|----------|------|
| `primary` | @NotBlank | 主供应商不能为空 |
| `providers` | @Size(min=1) | 至少配置一个供应商 |
| `apiKey` | @NotBlank | API密钥不能为空（必须通过环境变量传入） |
| `temperature` | @DecimalMin("0.0"), @DecimalMax("2.0") | 温度参数范围 |
| `maxTokens` | @Min(1), @Max(128000) | 最大Token数范围 |
| `timeout` | @Min(1), @Max(300) | 超时时间范围 |

---

## 四、核心组件设计

### 4.1 LLMProviderManager

**职责**：
- 根据场景（CHAT/EMOTION/MEMORY）选择Provider
- 实现自动故障转移
- 管理失败计数器

**关键方法**：
```java
// 获取主供应商的Provider（指定场景）
public LLMProvider getPrimaryProvider(Scenario scenario)

// 获取Provider（自动故障转移）
public Optional<LLMProvider> getProvider(String providerName, Scenario scenario)

// 获取失败次数
public int getFailureCount(String providerName)

// 清除所有失败计数
public void clearFailureCounters()
```

**场景枚举**：
```java
public enum Scenario {
    CHAT,       // 聊天对话
    EMOTION,    // 情绪分析
    MEMORY      // 记忆提取
}
```

### 4.2 LLMProviderFactory

**职责**：
- 从 `LlmProperties` 创建Provider实例
- 管理Provider缓存
- 支持不同供应商的实例化

**关键方法**：
```java
// 创建Provider实例
public LLMProvider createProvider(String providerName, Scenario scenario)

// 清除缓存
public void clearCache()
```

### 4.3 EmbeddingProviderManager

**职责**：
- 管理Embedding Provider
- 实现故障转移
- 批处理优化

**EmbeddingProvider接口**：
```java
public interface EmbeddingProvider {
    // 获取文本的向量表示
    float[] embed(String text);

    // 批量获取文本的向量表示
    List<float[]> embedBatch(List<String> texts);

    // 获取供应商名称
    String getProviderName();

    // 获取向量维度
    int getDimension();
}
```

### 4.4 Provider实现类改造

**构造函数变更**：
```java
// 旧代码
public DoubaoLLMProvider(LlmConfig config)

// 新代码
public DoubaoLLMProvider(
    LlmProperties.ProviderConfig config,
    String model,
    WebClient.Builder webClientBuilder
)
```

**不再依赖**：
- `LlmConfig` 实体类
- `LlmConfigService`
- 数据库连接

---

## 五、故障转移设计

### 5.1 故障转移流程

```
┌─────────────────┐
│ 请求LLM服务     │
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│ 尝试主供应商    │
│ doubao          │
└────────┬────────┘
         │
         ▼
    ┌────────┐
    │ 成功?  │
    └───┬────┘
        │
   ┌────┴────┐
   │ Yes     │ No
   ▼         ▼
┌──────┐  ┌─────────────┐
│ 返回  │  │ 记录失败    │
│ 结果  │  │ 失败计数+1  │
└──────┘  └──────┬──────┘
                 │
                 ▼
          ┌─────────────┐
          │ 尝试备用    │
          │ zhipu       │
          └──────┬──────┘
                 │
                 ▼
            ┌────────┐
            │ 成功?  │
            └───┬────┘
                │
           ┌────┴────┐
           │ Yes     │ No
           ▼         ▼
        ┌──────┐  ┌─────────────┐
        │ 返回  │  │ 尝试下一个  │
        │ 结果  │  │ 备用供应商  │
        └──────┘  └─────────────┘
```

### 5.2 故障转移配置

```yaml
failure-handling:
  max-retries: 3           # 每个供应商最大重试次数
  retry-delay: 1000        # 重试延迟（毫秒）
  log-failures: true       # 记录失败日志
```

### 5.3 触发条件

- **连接超时**：连接时间超过 `llm.timeout.connect`
- **读取超时**：读取时间超过 `llm.timeout.read`
- **网络异常**：网络连接失败

### 5.4 半自动故障转移

- 自动切换到备用供应商
- 记录详细日志
- 收集监控指标
- 不自动恢复（需手动干预或重启）

---

## 六、Service层改造

### 6.1 MessageServiceImpl

**变更前**：
```java
@Service
@RequiredArgsConstructor
public class MessageServiceImpl {
    private final LLMProvider llmProvider;  // 直接注入

    public MessageDTO sendMessage(MessageRequest request) {
        LLMResponse response = llmProvider.chat(request);
        // ...
    }
}
```

**变更后**：
```java
@Service
@RequiredArgsConstructor
public class MessageServiceImpl {
    private final LLMProviderManager llmProviderManager;  // 注入Manager

    public MessageDTO sendMessage(MessageRequest request) {
        LLMProvider llmProvider = llmProviderManager
            .getPrimaryProvider(Scenario.CHAT);
        LLMResponse response = llmProvider.chat(request);
        // ...
    }
}
```

### 6.2 EmotionAnalysisService

```java
@Service
@RequiredArgsConstructor
public class EmotionAnalysisServiceImpl {
    private final LLMProviderManager llmProviderManager;

    public EmotionResult analyzeEmotion(String content, Long userId) {
        LLMProvider emotionLlm = llmProviderManager
            .getPrimaryProvider(Scenario.EMOTION);
        // ...
    }
}
```

### 6.3 MemoryExtractionService

```java
@Service
@RequiredArgsConstructor
public class MemoryExtractionServiceImpl {
    private final LLMProviderManager llmProviderManager;

    @Async
    public void extractMemoryAsync(String userMessage, String aiResponse, Long conversationId) {
        LLMProvider memoryLlm = llmProviderManager
            .getPrimaryProvider(Scenario.MEMORY);
        // ...
    }
}
```

### 6.4 EmbeddingService

```java
@Service
@RequiredArgsConstructor
public class EmbeddingServiceImpl {
    private final EmbeddingProviderManager embeddingProviderManager;

    public float[] embedText(String text) {
        return embeddingProviderManager.getPrimaryProvider().embed(text);
    }
}
```

---

## 七、监控和可观测性

### 7.1 监控指标

| 指标 | 类型 | 标签 | 说明 |
|------|------|------|------|
| `llm.{provider}.success` | Timer | provider | LLM成功调用耗时 |
| `llm.{provider}.failure` | Counter | provider | LLM失败调用次数 |
| `llm.provider.switch` | Counter | from, to | 供应商切换次数 |
| `embedding.{provider}.success` | Timer | provider | Embedding成功调用耗时 |
| `embedding.{provider}.failure` | Counter | provider | Embedding失败调用次数 |

### 7.2 健康检查

**端点**：`/actuator/health`

**响应示例**：
```json
{
  "status": "UP",
  "components": {
    "llm": {
      "status": "UP",
      "details": {
        "llm.primary": "doubao",
        "llm.failures": 0,
        "embedding.primary": "zhipu",
        "embedding.failures": 0
      }
    }
  }
}
```

**降级规则**：
- 失败次数 > 5：状态变为 `DOWN`

---

## 八、迁移计划

### 8.1 迁移步骤

**阶段1：准备工作（1天）**
1. 创建feature分支
2. 创建新的配置类
3. 更新YML配置文件

**阶段2：实现新的Provider管理（2天）**
4. 实现核心组件
5. 重构现有Provider类
6. 添加监控组件

**阶段3：Service层迁移（1天）**
7. 修改Service实现类
8. 更新Controller层

**阶段4：测试验证（1天）**
9. 编写单元测试
10. 集成测试

**阶段5：清理和上线（0.5天）**
11. 删除废弃代码
12. 数据库迁移（可选）
13. 更新文档

**总计**：5.5天

### 8.2 需要删除的类

```bash
# LlmConfig相关
application/service/LlmConfigService.java
application/service/impl/LlmConfigServiceImpl.java
infrastructure/mapper/LlmConfigMapper.java
domain/entity/LlmConfig.java

# LLMFactory（将被重构为LLMProviderFactory）
application/service/llm/LLMFactory.java
```

### 8.3 向后兼容性

- `LLMProvider` 接口保持不变
- Service层接口保持不变
- API接口保持不变
- 仅内部实现变更

---

## 九、测试策略

### 9.1 单元测试

**配置加载测试**：
```java
@Test
void testConfigurationBinding() {
    // 验证YML配置正确绑定到LlmProperties
}
```

**Provider创建测试**：
```java
@Test
void testProviderCreation() {
    // 验证Provider正确创建
}
```

**故障转移测试**：
```java
@Test
void testFailureTransfer() {
    // 验证主供应商失败后切换到备用
}
```

### 9.2 集成测试

**端到端测试**：
- 聊天流程测试
- 情绪分析测试
- 记忆提取测试
- Embedding测试

### 9.3 性能测试

- Provider创建性能
- 缓存命中率
- 故障转移耗时

---

## 十、风险评估

### 10.1 技术风险

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 配置错误导致服务不可用 | 高 | 启动时校验配置，提供详细错误信息 |
| 故障转移逻辑缺陷 | 中 | 充分的单元测试和集成测试 |
| Provider缓存失效 | 低 | 提供手动清除缓存的接口 |

### 10.2 回滚方案

如果迁移后出现问题，可以：
1. 回滚到之前的commit
2. 恢复 `t_llm_config` 表的使用
3. 临时通过环境变量切换配置源

---

## 十一、安全考虑

### 11.1 API密钥管理

- **禁止**在YML中硬编码API密钥
- **必须**通过环境变量传入：`${PROVIDER_API_KEY:}`
- 启动时校验API密钥是否存在

### 11.2 配置加密

当前不使用配置加密（如Jasypt），因为：
- 所有敏感信息通过环境变量传入
- 容器编排系统（K8s）提供Secret管理
- 符合12-Factor App最佳实践

---

## 十二、后续优化

### 12.1 短期优化（1-2周）

1. 添加配置热更新支持（可选）
2. 优化缓存策略
3. 增强监控指标

### 12.2 长期优化（1-3月）

1. 集成配置中心（Nacos/Apollo）
2. 实现动态限流
3. 多地域部署优化

---

## 附录

### A. 配置文件示例

**完整配置示例**：参见第三节

### B. 类清单

**新增类**：
- `LlmProperties.java` - LLM配置属性类
- `EmbeddingProperties.java` - Embedding配置属性类
- `AiModelProperties.java` - AI模型配置统一管理
- `LLMProviderManager.java` - LLM Provider管理器
- `LLMProviderFactory.java` - LLM Provider工厂
- `EmbeddingProvider.java` - Embedding Provider接口
- `EmbeddingProviderManager.java` - Embedding Provider管理器
- `LLMMetrics.java` - 监控指标收集
- `LLMHealthIndicator.java` - 健康检查
- `ZhipuEmbeddingProvider.java` - 智谱Embedding实现
- `DoubaoEmbeddingProvider.java` - 豆包Embedding实现

**修改类**：
- `MessageServiceImpl.java`
- `EmotionAnalysisServiceImpl.java`
- `MemoryExtractionServiceImpl.java`
- `EmbeddingServiceImpl.java`
- `ZhipuLLMProvider.java`
- `DoubaoLLMProvider.java`
- `QwenLLMProvider.java`
- `KimiLLMProvider.java`

**删除类**：
- `LlmConfigService.java`
- `LlmConfigServiceImpl.java`
- `LlmConfigMapper.java`
- `LlmConfig.java`
- `LLMFactory.java`（旧版）

### C. 参考资料

- [Spring Boot Configuration Properties](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.external-config.typesafe-configuration-properties)
- [Micrometer Metrics](https://micrometer.io/docs)
- [Spring Boot Actuator](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)

---

**文档版本**: v1.0
**最后更新**: 2026-04-10
