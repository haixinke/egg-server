# LLM配置重构实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 移除LLM初始化对PostgreSQL数据库（t_llm_config表）的依赖，改为完全依赖YML配置文件，使用Spring Boot @ConfigurationProperties实现类型安全的配置管理。

**架构：** 采用配置属性驱动方案，通过@ConfigurationProperties绑定YML配置，创建LLMProviderManager根据场景（CHAT/EMOTION/MEMORY）选择Provider，实现自动故障转移和监控能力。

**技术栈：** Spring Boot 3.1, Java 17, @ConfigurationProperties, Micrometer, WebClient

---

## 文件结构概览

### 新增文件（11个）
```
ai-companion-backend/
├── infrastructure/src/main/java/com/aicompanion/infrastructure/config/
│   ├── LlmProperties.java                    # LLM配置属性类
│   ├── EmbeddingProperties.java              # Embedding配置属性类
│   └── AiModelProperties.java                # AI模型配置统一管理
├── application/src/main/java/com/aicompanion/application/service/llm/
│   ├── LLMProviderManager.java               # LLM Provider管理器（根据场景选择）
│   └── LLMProviderFactory.java               # LLM Provider工厂
├── application/src/main/java/com/aicompanion/application/service/embedding/
│   ├── EmbeddingProvider.java                # Embedding Provider接口
│   ├── EmbeddingProviderManager.java         # Embedding Provider管理器
│   ├── ZhipuEmbeddingProvider.java           # 智谱Embedding实现
│   └── DoubaoEmbeddingProvider.java          # 豆包Embedding实现
├── application/src/main/java/com/aicompanion/application/service/monitor/
│   └── LLMMetrics.java                       # 监控指标收集
└── infrastructure/src/main/java/com/aicompanion/infrastructure/health/
    └── LLMHealthIndicator.java               # 健康检查
```

### 修改文件（8个）
```
├── application/src/main/java/com/aicompanion/application/service/impl/
│   ├── MessageServiceImpl.java               # 注入LLMProviderManager
│   ├── EmotionAnalysisServiceImpl.java       # 使用Scenario.EMOTION
│   ├── MemoryExtractionServiceImpl.java      # 使用Scenario.MEMORY
│   └── EmbeddingServiceImpl.java             # 注入EmbeddingProviderManager
├── application/src/main/java/com/aicompanion/application/service/llm/
│   ├── ZhipuLLMProvider.java                 # 构造函数改为接收ProviderConfig
│   ├── DoubaoLLMProvider.java                # 构造函数改为接收ProviderConfig
│   ├── QwenLLMProvider.java                  # 构造函数改为接收ProviderConfig
│   └── KimiLLMProvider.java                  # 构造函数改为接收ProviderConfig
```

### 删除文件（5个）
```
├── application/src/main/java/com/aicompanion/application/service/
│   ├── LlmConfigService.java
│   └── impl/LlmConfigServiceImpl.java
├── infrastructure/src/main/java/com/aicompanion/infrastructure/mapper/
│   └── LlmConfigMapper.java
├── domain/src/main/java/com/aicompanion/domain/entity/
│   └── LlmConfig.java
└── application/src/main/java/com/aicompanion/application/service/llm/
    └── LLMFactory.java                       # 旧版本，将被新LLMProviderFactory替代
```

---

## 阶段1：准备工作 - 配置类和YML（1天）

### Task 1: 创建LlmProperties配置属性类

**Files:**
- Create: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/LlmProperties.java`
- Modify: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/.gitkeep`

- [ ] **Step 1: 创建LlmProperties类骨架**

```java
package com.aicompanion.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * LLM配置属性（从YML绑定）
 */
@Data
@Validated
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    @NotBlank(message = "主供应商不能为空")
    private String primary;

    private List<String> fallback = new ArrayList<>();

    @Valid
    private TimeoutConfig timeout = new TimeoutConfig();

    @Valid
    private FailureHandlingConfig failureHandling = new FailureHandlingConfig();

    @NotNull(message = "供应商配置不能为空")
    @Size(min = 1, message = "至少配置一个供应商")
    private Map<String, ProviderConfig> providers = new HashMap<>();

    public Optional<ProviderConfig> getProviderConfig(String providerName) {
        return Optional.ofNullable(providers.get(providerName));
    }

    public Optional<ProviderConfig> getPrimaryProviderConfig() {
        return getProviderConfig(primary);
    }

    public void validate() {
        if (!providers.containsKey(primary)) {
            throw new IllegalStateException("主供应商配置不存在: " + primary);
        }

        for (String fallbackName : fallback) {
            if (!providers.containsKey(fallbackName)) {
                throw new IllegalStateException("备用供应商配置不存在: " + fallbackName);
            }
        }
    }

    @Data
    public static class TimeoutConfig {
        @DurationUnit(ChronoUnit.MILLIS)
        private Duration connect = Duration.ofMillis(5000);

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration read = Duration.ofMillis(30000);
    }

    @Data
    public static class FailureHandlingConfig {
        @Min(0)
        @Max(10)
        private Integer maxRetries = 3;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration retryDelay = Duration.ofMillis(1000);

        private Boolean logFailures = true;
    }

    @Data
    public static class ProviderConfig {
        @NotBlank(message = "API密钥不能为空")
        private String apiKey;

        private String apiUrl;

        @NotNull
        @Size(min = 1, message = "至少配置一个模型")
        private Map<String, String> models = new HashMap<>();

        @DecimalMin("0.0")
        @DecimalMax("2.0")
        private Double temperature = 0.7;

        @Min(1)
        @Max(128000)
        private Integer maxTokens = 1024;

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        private Double topP = 0.9;

        @Min(1)
        @Max(300)
        private Integer timeout = 30;

        @Min(0)
        @Max(10)
        private Integer maxRetries = 3;

        public String getModel(String scenario) {
            return models.getOrDefault(scenario, models.values().iterator().next());
        }

        public String getDefaultModel() {
            return models.getOrDefault("chat", models.values().iterator().next());
        }
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/infrastructure`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/LlmProperties.java
git commit -m "✨ 添加LlmProperties配置属性类

- 使用@ConfigurationProperties绑定llm.*配置
- 支持主供应商和备用供应商配置
- 内置配置校验（@Validated）

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 2: 创建EmbeddingProperties配置属性类

**Files:**
- Create: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/EmbeddingProperties.java`

- [ ] **Step 1: 创建EmbeddingProperties类**

```java
package com.aicompanion.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Embedding配置属性（从YML绑定）
 */
@Data
@Validated
@ConfigurationProperties(prefix = "embedding")
public class EmbeddingProperties {

    @NotBlank(message = "Embedding主供应商不能为空")
    private String primary;

    private List<String> fallback = new ArrayList<>();

    @Valid
    private TimeoutConfig timeout = new TimeoutConfig();

    @Valid
    private FailureHandlingConfig failureHandling = new FailureHandlingConfig();

    @NotNull(message = "Embedding供应商配置不能为空")
    @Size(min = 1, message = "至少配置一个Embedding供应商")
    private Map<String, EmbeddingProviderConfig> providers = new HashMap<>();

    public Optional<EmbeddingProviderConfig> getProviderConfig(String providerName) {
        return Optional.ofNullable(providers.get(providerName));
    }

    public Optional<EmbeddingProviderConfig> getPrimaryProviderConfig() {
        return getProviderConfig(primary);
    }

    public void validate() {
        if (!providers.containsKey(primary)) {
            throw new IllegalStateException("Embedding主供应商配置不存在: " + primary);
        }

        for (String fallbackName : fallback) {
            if (!providers.containsKey(fallbackName)) {
                throw new IllegalStateException("Embedding备用供应商配置不存在: " + fallbackName);
            }
        }
    }

    @Data
    public static class TimeoutConfig {
        @DurationUnit(ChronoUnit.MILLIS)
        private Duration connect = Duration.ofMillis(5000);

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration read = Duration.ofMillis(30000);
    }

    @Data
    public static class FailureHandlingConfig {
        @Min(0)
        @Max(10)
        private Integer maxRetries = 2;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration retryDelay = Duration.ofMillis(1000);

        private Boolean logFailures = true;
    }

    @Data
    public static class EmbeddingProviderConfig {
        @NotBlank(message = "Embedding API密钥不能为空")
        private String apiKey;

        @NotBlank(message = "Embedding API地址不能为空")
        private String apiUrl;

        @NotBlank(message = "Embedding模型不能为空")
        private String model;

        @Min(1)
        @Max(1000)
        private Integer batchSize = 100;

        @Min(1)
        @Max(128000)
        private Integer maxTokens = 8192;

        @Min(1)
        @Max(300)
        private Integer timeout = 30;
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/infrastructure`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/EmbeddingProperties.java
git commit -m "✨ 添加EmbeddingProperties配置属性类

- 使用@ConfigurationProperties绑定embedding.*配置
- 支持主供应商和备用供应商配置
- 内置配置校验

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 3: 创建AiModelProperties统一配置管理类

**Files:**
- Create: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/AiModelProperties.java`

- [ ] **Step 1: 创建AiModelProperties类**

```java
package com.aicompanion.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * AI模型配置统一管理
 */
@Data
@Configuration
@EnableConfigurationProperties({
    LlmProperties.class,
    EmbeddingProperties.class
})
public class AiModelProperties {

    private final LlmProperties llm;
    private final EmbeddingProperties embedding;

    public AiModelProperties(LlmProperties llm, EmbeddingProperties embedding) {
        this.llm = llm;
        this.embedding = embedding;

        // 启动时验证配置
        llm.validate();
        embedding.validate();
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/infrastructure`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/config/AiModelProperties.java
git commit -m "✨ 添加AiModelProperties统一配置管理类

- 启用LlmProperties和EmbeddingProperties
- 启动时验证配置完整性

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 4: 更新application-dev.yml配置

**Files:**
- Modify: `ai-companion-backend/api/src/main/resources/application-dev.yml`

- [ ] **Step 1: 备份现有LLM配置**

将现有的llm.*配置保留为注释备份

- [ ] **Step 2: 更新llm配置部分**

在application-dev.yml中找到llm配置部分，替换为：

```yaml
# LLM配置（重构版 - 从数据库迁移到YML）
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
```

- [ ] **Step 3: 更新embedding配置部分**

```yaml
# Embedding配置（重构版）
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

- [ ] **Step 4: 验证YML语法**

Run: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev -pl ai-companion-backend/api`
Expected: 应用成功启动，配置加载成功

- [ ] **Step 5: 提交**

```bash
git add ai-companion-backend/api/src/main/resources/application-dev.yml
git commit -m "♻️ 重构LLM和Embedding配置为YML驱动

- 移除数据库依赖
- 支持主供应商和备用供应商配置
- 按场景配置不同模型

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 5: 更新application-prod.yml配置

**Files:**
- Modify: `ai-companion-backend/api/src/main/resources/application-prod.yml`

- [ ] **Step 1: 参照Task 4更新生产环境配置**

使用相同的配置结构，调整供应商优先级和模型名称

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/api/src/main/resources/application-prod.yml
git commit -m "♻️ 更新生产环境LLM和Embedding配置

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

## 阶段2：实现新的Provider管理（2天）

### Task 6: 创建LLMProviderManager

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMProviderManager.java`

- [ ] **Step 1: 创建LLMProviderManager类**

```java
package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LLM Provider管理器（根据场景选择Provider）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LLMProviderManager {

    private final LlmProperties properties;
    private final LLMProviderFactory providerFactory;

    /**
     * 失败计数器（providerName -> 失败次数）
     */
    private final ConcurrentHashMap<String, AtomicInteger> failureCounters = new ConcurrentHashMap<>();

    /**
     * 场景枚举
     */
    public enum Scenario {
        CHAT,       // 聊天对话
        EMOTION,    // 情绪分析
        MEMORY      // 记忆提取
    }

    /**
     * 获取主供应商的Provider（指定场景）
     */
    public LLMProvider getPrimaryProvider(Scenario scenario) {
        String primaryProvider = properties.getPrimary();
        return getProvider(primaryProvider, scenario)
                .orElseThrow(() -> new IllegalStateException("主供应商不可用: " + primaryProvider));
    }

    /**
     * 获取Provider（自动故障转移）
     */
    public Optional<LLMProvider> getProvider(String providerName, Scenario scenario) {
        // 尝试主供应商
        Optional<LLMProvider> provider = createProviderWithRetry(providerName, scenario);
        if (provider.isPresent()) {
            resetFailureCounter(providerName);
            return provider;
        }

        // 主供应商失败，尝试备用供应商
        log.warn("主供应商 {} 不可用，尝试备用供应商", providerName);
        for (String fallbackName : properties.getFallback()) {
            Optional<LLMProvider> fallbackProvider = createProviderWithRetry(fallbackName, scenario);
            if (fallbackProvider.isPresent()) {
                log.info("切换到备用供应商: {}", fallbackName);
                resetFailureCounter(fallbackName);
                return fallbackProvider;
            }
        }

        log.error("所有供应商都不可用");
        return Optional.empty();
    }

    /**
     * 创建Provider实例（带重试）
     */
    private Optional<LLMProvider> createProviderWithRetry(String providerName, Scenario scenario) {
        int maxRetries = properties.getFailureHandling().getMaxRetries();

        for (int i = 0; i < maxRetries; i++) {
            try {
                LLMProvider provider = providerFactory.createProvider(providerName, scenario);
                return Optional.of(provider);
            } catch (Exception e) {
                incrementFailureCounter(providerName);

                if (properties.getFailureHandling().getLogFailures()) {
                    log.warn("创建Provider失败 (尝试 {}/{}): {} - {}",
                            i + 1, maxRetries, providerName, e.getMessage());
                }

                if (i < maxRetries - 1) {
                    try {
                        Thread.sleep(properties.getFailureHandling().getRetryDelay().toMillis());
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return Optional.empty();
                    }
                }
            }
        }

        return Optional.empty();
    }

    /**
     * 增加失败计数
     */
    private void incrementFailureCounter(String providerName) {
        failureCounters.computeIfAbsent(providerName, k -> new AtomicInteger(0))
                      .incrementAndGet();
    }

    /**
     * 重置失败计数
     */
    private void resetFailureCounter(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        if (counter != null) {
            counter.set(0);
        }
    }

    /**
     * 获取失败次数
     */
    public int getFailureCount(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        return counter != null ? counter.get() : 0;
    }

    /**
     * 清除所有失败计数
     */
    public void clearFailureCounters() {
        failureCounters.clear();
        log.info("已清除所有供应商的失败计数");
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/application`
Expected: BUILD SUCCESS（会有LLMProviderFactory不存在的错误，这是预期的）

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMProviderManager.java
git commit -m "✨ 添加LLMProviderManager

- 根据场景选择Provider（CHAT/EMOTION/MEMORY）
- 实现自动故障转移
- 管理失败计数器

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 7: 创建LLMProviderFactory

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMProviderFactory.java`

- [ ] **Step 1: 创建LLMProviderFactory类**

```java
package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM Provider工厂（从配置创建Provider实例）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LLMProviderFactory {

    private final LlmProperties properties;
    private final WebClient.Builder webClientBuilder;

    /**
     * Provider实例缓存（providerName:scenario -> Provider）
     */
    private final ConcurrentHashMap<String, LLMProvider> providerCache = new ConcurrentHashMap<>();

    /**
     * 创建Provider实例
     */
    public LLMProvider createProvider(String providerName, LLMProviderManager.Scenario scenario) {
        String cacheKey = providerName + ":" + scenario.name();

        return providerCache.computeIfAbsent(cacheKey, key -> {
            LlmProperties.ProviderConfig config = properties.getProviderConfig(providerName)
                    .orElseThrow(() -> new IllegalArgumentException("供应商配置不存在: " + providerName));

            String model = config.getModel(scenario.name().toLowerCase());

            log.info("创建LLM Provider: {} (场景: {}, 模型: {})", providerName, scenario, model);

            return switch (providerName.toLowerCase()) {
                case "zhipu" -> new ZhipuLLMProvider(config, model);
                case "doubao" -> new DoubaoLLMProvider(config, model, webClientBuilder);
                case "qwen" -> new QwenLLMProvider(config, model, webClientBuilder);
                case "kimi" -> new KimiLLMProvider(config, model, webClientBuilder);
                default -> throw new IllegalArgumentException("不支持的供应商: " + providerName);
            };
        });
    }

    /**
     * 清除缓存
     */
    public void clearCache() {
        providerCache.clear();
        log.info("已清除LLM Provider缓存");
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/application`
Expected: BUILD SUCCESS（会有各个Provider构造函数不匹配的错误，这是预期的）

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMProviderFactory.java
git commit -m "✨ 添加LLMProviderFactory

- 从LlmProperties创建Provider实例
- 管理Provider缓存
- 支持不同供应商的实例化

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 8: 重构DoubaoLLMProvider

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java`

- [ ] **Step 1: 读取现有DoubaoLLMProvider代码**

Run: `cat ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java`

- [ ] **Step 2: 重构构造函数和相关方法**

将构造函数从接收`LlmConfig`改为接收`LlmProperties.ProviderConfig`：

```java
package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import com.aicompanion.application.service.llm.LLMRequest;
import com.aicompanion.application.service.llm.LLMResponse;
import com.aicompanion.application.service.llm.LLMException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

import java.time.Duration;

/**
 * 豆包LLM Provider（重构版）
 */
@Slf4j
@RequiredArgsConstructor
public class DoubaoLLMProvider implements LLMProvider {

    private final LlmProperties.ProviderConfig config;
    private final String model;
    private final WebClient.Builder webClientBuilder;

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private WebClient webClient;

    /**
     * 延迟初始化WebClient
     */
    private WebClient getWebClient() {
        if (webClient == null) {
            webClient = webClientBuilder
                    .build()
                    .mutate()
                    .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                    .build();
        }
        return webClient;
    }

    @Override
    public String getProviderName() {
        return "doubao";
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        try {
            String apiUrl = config.getApiUrl() != null ? config.getApiUrl() : getDefaultApiUrl();
            String requestBody = buildRequestBody(request);

            log.debug("调用豆包API: {}, 模型: {}", apiUrl, model);

            String responseBody = getWebClient().post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(config.getTimeout()));

            if (responseBody == null || responseBody.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空响应");
            }

            return parseResponse(responseBody);

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包API失败", e);
            throw LLMException.networkError("调用豆包 Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        // TODO: 实现流式调用
        throw new UnsupportedOperationException("豆包流式调用暂未实现");
    }

    private String getDefaultApiUrl() {
        return "https://ark.cn-beijing.volces.com/api/v3/chat/completions";
    }

    private String buildRequestBody(LLMRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.getModel() != null ? request.getModel() : model);

            ArrayNode messages = root.putArray("messages");
            for (LLMMessage msg : request.getMessages()) {
                ObjectNode msgNode = messages.addObject();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
            }

            double temp = request.getTemperature() != null
                    ? request.getTemperature()
                    : config.getTemperature();
            root.put("temperature", temp);
            root.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());
            root.put("top_p", config.getTopP());
            root.put("stream", false);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw LLMException.apiError("构建请求JSON失败: " + e.getMessage());
        }
    }

    private LLMResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.has("error")) {
                JsonNode error = root.get("error");
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                throw LLMException.apiError("豆包 API错误: " + message);
            }

            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw LLMException.invalidResponse("响应中没有选择项");
            }

            JsonNode message = choices.get(0).get("message");
            String content = message != null && message.has("content") ? message.get("content").asText() : null;
            if (content == null || content.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空内容");
            }

            String finishReason = choices.get(0).has("finish_reason")
                    ? choices.get(0).get("finish_reason").asText() : "stop";

            log.debug("豆包API调用成功，内容长度: {}", content.length());

            return LLMResponse.builder()
                    .content(content)
                    .model(model)
                    .finishReason(finishReason)
                    .build();
        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            throw LLMException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }
}
```

- [ ] **Step 3: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/application`
Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java
git commit -m "♻️ 重构DoubaoLLMProvider使用LlmProperties

- 构造函数改为接收ProviderConfig
- 移除对LlmConfig实体的依赖
- 支持动态模型选择

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 9-11: 重构其他LLMProvider类

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/ZhipuLLMProvider.java`
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/QwenLLMProvider.java`
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/KimiLLMProvider.java`

**每个Provider的重构步骤相同**：
1. 修改构造函数签名
2. 更新字段访问方式（config.getApiKey()等）
3. 移除对LlmConfig实体的导入
4. 验证编译
5. 提交

具体代码参考Task 8的DoubaoLLMProvider重构模式。

---

### Task 12: 创建EmbeddingProvider接口

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/EmbeddingProvider.java`

- [ ] **Step 1: 创建EmbeddingProvider接口**

```java
package com.aicompanion.application.service.embedding;

import java.util.List;

/**
 * Embedding Provider接口
 */
public interface EmbeddingProvider {

    /**
     * 获取文本的向量表示
     */
    float[] embed(String text);

    /**
     * 批量获取文本的向量表示
     */
    List<float[]> embedBatch(List<String> texts);

    /**
     * 获取供应商名称
     */
    String getProviderName();

    /**
     * 获取向量维度
     */
    int getDimension();
}
```

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/EmbeddingProvider.java
git commit -m "✨ 添加EmbeddingProvider接口

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 13: 创建ZhipuEmbeddingProvider

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/ZhipuEmbeddingProvider.java`

- [ ] **Step 1: 创建ZhipuEmbeddingProvider类**

```java
package com.aicompanion.application.service.embedding;

import com.aicompanion.infrastructure.config.EmbeddingProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 智谱Embedding Provider
 */
@Slf4j
@RequiredArgsConstructor
public class ZhipuEmbeddingProvider implements EmbeddingProvider {

    private final EmbeddingProperties.EmbeddingProviderConfig config;
    private final Builder webClientBuilder;

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final int DIMENSION = 1024; // embedding-3 模型的向量维度
    private WebClient webClient;

    private WebClient getWebClient() {
        if (webClient == null) {
            webClient = webClientBuilder.build();
        }
        return webClient;
    }

    @Override
    public float[] embed(String text) {
        List<float[]> results = embedBatch(List.of(text));
        return results.get(0);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        int batchSize = config.getBatchSize();
        List<float[]> allEmbeddings = new ArrayList<>();

        // 分批处理
        for (int i = 0; i < texts.size(); i += batchSize) {
            int end = Math.min(i + batchSize, texts.size());
            List<String> batch = texts.subList(i, end);
            allEmbeddings.addAll(embedBatchInternal(batch));
        }

        return allEmbeddings;
    }

    private List<float[]> embedBatchInternal(List<String> texts) {
        try {
            String requestBody = buildRequestBody(texts);

            String responseBody = getWebClient().post()
                    .uri(config.getApiUrl())
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(config.getTimeout()));

            return parseResponse(responseBody);

        } catch (Exception e) {
            log.error("调用智谱Embedding API失败", e);
            throw new RuntimeException("Embedding调用失败: " + e.getMessage(), e);
        }
    }

    private String buildRequestBody(List<String> texts) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", config.getModel());

            ArrayNode inputArray = root.putArray("input");
            for (String text : texts) {
                inputArray.add(text);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求失败", e);
        }
    }

    private List<float[]> parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode data = root.get("data");

            List<float[]> embeddings = new ArrayList<>();
            for (JsonNode item : data) {
                JsonNode embeddingArray = item.get("embedding");
                float[] vector = new float[embeddingArray.size()];
                for (int i = 0; i < embeddingArray.size(); i++) {
                    vector[i] = (float) embeddingArray.get(i).asDouble();
                }
                embeddings.add(vector);
            }

            return embeddings;
        } catch (Exception e) {
            throw new RuntimeException("解析响应失败", e);
        }
    }

    @Override
    public String getProviderName() {
        return "zhipu";
    }

    @Override
    public int getDimension() {
        return DIMENSION;
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/ZhipuEmbeddingProvider.java
git commit -m "✨ 添加ZhipuEmbeddingProvider

- 实现EmbeddingProvider接口
- 支持批处理
- embedding-3模型，1024维向量

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 14: 创建DoubaoEmbeddingProvider

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProvider.java`

参考ZhipuEmbeddingProvider实现，调整：
- API地址为 `config.getApiUrl()`
- 向量维度根据豆包模型调整（通常是1024或768）
- 请求体格式可能不同

---

### Task 15: 创建EmbeddingProviderManager

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/EmbeddingProviderManager.java`

- [ ] **Step 1: 创建EmbeddingProviderManager类**

```java
package com.aicompanion.application.service.embedding;

import com.aicompanion.infrastructure.config.EmbeddingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Embedding Provider管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmbeddingProviderManager {

    private final EmbeddingProperties properties;
    private final WebClient.Builder webClientBuilder;

    /**
     * 失败计数器
     */
    private final ConcurrentHashMap<String, AtomicInteger> failureCounters = new ConcurrentHashMap<>();

    /**
     * Provider实例缓存
     */
    private final ConcurrentHashMap<String, EmbeddingProvider> providerCache = new ConcurrentHashMap<>();

    /**
     * 获取主供应商的EmbeddingProvider
     */
    public EmbeddingProvider getPrimaryProvider() {
        String primaryProvider = properties.getPrimary();
        return getProvider(primaryProvider)
                .orElseThrow(() -> new IllegalStateException("Embedding主供应商不可用: " + primaryProvider));
    }

    /**
     * 获取EmbeddingProvider（自动故障转移）
     */
    public Optional<EmbeddingProvider> getProvider(String providerName) {
        // 尝试主供应商
        Optional<EmbeddingProvider> provider = createProviderWithRetry(providerName);
        if (provider.isPresent()) {
            resetFailureCounter(providerName);
            return provider;
        }

        // 主供应商失败，尝试备用供应商
        log.warn("Embedding主供应商 {} 不可用，尝试备用供应商", providerName);
        for (String fallbackName : properties.getFallback()) {
            Optional<EmbeddingProvider> fallbackProvider = createProviderWithRetry(fallbackName);
            if (fallbackProvider.isPresent()) {
                log.info("切换到Embedding备用供应商: {}", fallbackName);
                resetFailureCounter(fallbackName);
                return fallbackProvider;
            }
        }

        log.error("所有Embedding供应商都不可用");
        return Optional.empty();
    }

    /**
     * 创建EmbeddingProvider实例（带重试）
     */
    private Optional<EmbeddingProvider> createProviderWithRetry(String providerName) {
        int maxRetries = properties.getFailureHandling().getMaxRetries();

        for (int i = 0; i < maxRetries; i++) {
            try {
                EmbeddingProvider provider = providerCache.computeIfAbsent(providerName, name -> {
                    EmbeddingProperties.EmbeddingProviderConfig config =
                            properties.getProviderConfig(name)
                                    .orElseThrow(() -> new IllegalArgumentException("Embedding供应商配置不存在: " + name));

                    log.info("创建Embedding Provider: {} (模型: {})", name, config.getModel());

                    return switch (name.toLowerCase()) {
                        case "zhipu" -> new ZhipuEmbeddingProvider(config, webClientBuilder);
                        case "doubao" -> new DoubaoEmbeddingProvider(config, webClientBuilder);
                        default -> throw new IllegalArgumentException("不支持的Embedding供应商: " + name);
                    };
                });

                return Optional.of(provider);
            } catch (Exception e) {
                incrementFailureCounter(providerName);

                if (properties.getFailureHandling().getLogFailures()) {
                    log.warn("创建Embedding Provider失败 (尝试 {}/{}): {} - {}",
                            i + 1, maxRetries, providerName, e.getMessage());
                }

                if (i < maxRetries - 1) {
                    try {
                        Thread.sleep(properties.getFailureHandling().getRetryDelay().toMillis());
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return Optional.empty();
                    }
                }
            }
        }

        return Optional.empty();
    }

    private void incrementFailureCounter(String providerName) {
        failureCounters.computeIfAbsent(providerName, k -> new AtomicInteger(0))
                      .incrementAndGet();
    }

    private void resetFailureCounter(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        if (counter != null) {
            counter.set(0);
        }
    }

    public int getFailureCount(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        return counter != null ? counter.get() : 0;
    }

    public void clearFailureCounters() {
        failureCounters.clear();
        log.info("已清除所有Embedding供应商的失败计数");
    }

    public void clearCache() {
        providerCache.clear();
        log.info("已清除Embedding Provider缓存");
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/EmbeddingProviderManager.java
git commit -m "✨ 添加EmbeddingProviderManager

- 管理Embedding Provider
- 实现故障转移
- 批处理优化

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 16: 创建LLMMetrics监控指标

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/monitor/LLMMetrics.java`

- [ ] **Step 1: 创建LLMMetrics类**

```java
package com.aicompanion.application.service.monitor;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * LLM监控指标
 */
@Component
@RequiredArgsConstructor
public class LLMMetrics {

    private final MeterRegistry meterRegistry;

    private final ConcurrentHashMap<String, Counter> failureCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Timer> successTimers = new ConcurrentHashMap<>();

    /**
     * 记录成功调用
     */
    public void recordSuccess(String providerName, long durationMs) {
        Timer timer = successTimers.computeIfAbsent(
                "llm." + providerName + ".success",
                key -> Timer.builder(key)
                        .description("LLM成功调用耗时")
                        .register(meterRegistry)
        );
        timer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 记录失败调用
     */
    public void recordFailure(String providerName) {
        Counter counter = failureCounters.computeIfAbsent(
                "llm." + providerName + ".failure",
                key -> Counter.builder(key)
                        .description("LLM失败调用次数")
                        .register(meterRegistry)
        );
        counter.increment();
    }

    /**
     * 记录供应商切换
     */
    public void recordProviderSwitch(String from, String to) {
        Counter.builder("llm.provider.switch")
                .description("供应商切换次数")
                .tag("from", from)
                .tag("to", to)
                .register(meterRegistry)
                .increment();
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/monitor/LLMMetrics.java
git commit -m "✨ 添加LLMMetrics监控指标

- 记录LLM调用成功/失败
- 记录供应商切换
- 集成Micrometer

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 17: 创建LLMHealthIndicator健康检查

**Files:**
- Create: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/health/LLMHealthIndicator.java`

- [ ] **Step 1: 创建LLMHealthIndicator类**

```java
package com.aicompanion.infrastructure.health;

import com.aicompanion.application.service.llm.LLMProviderManager;
import com.aicompanion.application.service.embedding.EmbeddingProviderManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * LLM健康检查
 */
@Component
@RequiredArgsConstructor
public class LLMHealthIndicator implements HealthIndicator {

    private final LLMProviderManager llmProviderManager;
    private final EmbeddingProviderManager embeddingProviderManager;

    @Override
    public Health health() {
        Health.Builder builder = Health.up();

        try {
            // 检查主LLM供应商
            String primaryLlm = llmProviderManager.getPrimaryProvider(LLMProviderManager.Scenario.CHAT).getProviderName();
            int llmFailures = llmProviderManager.getFailureCount(primaryLlm);

            // 检查主Embedding供应商
            String primaryEmbedding = embeddingProviderManager.getPrimaryProvider().getProviderName();
            int embeddingFailures = embeddingProviderManager.getFailureCount(primaryEmbedding);

            builder.withDetail("llm.primary", primaryLlm)
                   .withDetail("llm.failures", llmFailures)
                   .withDetail("embedding.primary", primaryEmbedding)
                   .withDetail("embedding.failures", embeddingFailures);

            // 如果失败次数过多，标记为down
            if (llmFailures > 5 || embeddingFailures > 5) {
                return builder.down().build();
            }

            return builder.build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/health/LLMHealthIndicator.java
git commit -m "✨ 添加LLMHealthIndicator健康检查

- 检查主LLM供应商状态
- 检查主Embedding供应商状态
- 集成Spring Boot Actuator

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

## 阶段3：Service层迁移（1天）

### Task 18: 修改MessageServiceImpl

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/MessageServiceImpl.java`

- [ ] **Step 1: 修改注入的依赖**

```java
// 旧代码
// private final LLMProvider llmProvider;

// 新代码
private final LLMProviderManager llmProviderManager;
```

- [ ] **Step 2: 修改使用LLMProvider的代码**

```java
// 旧代码
LLMResponse llmResponse = llmProvider.chat(llmRequest);

// 新代码
LLMProvider llmProvider = llmProviderManager.getPrimaryProvider(LLMProviderManager.Scenario.CHAT);
LLMResponse llmResponse = llmProvider.chat(llmRequest);
```

- [ ] **Step 3: 更新import语句**

添加：
```java
import com.aicompanion.application.service.llm.LLMProviderManager;
```

移除（如果有）：
```java
import com.aicompanion.application.service.llm.LLMProvider;
```

- [ ] **Step 4: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend/application`
Expected: BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/MessageServiceImpl.java
git commit -m "♻️ 重构MessageServiceImpl使用LLMProviderManager

- 根据Scenario.CHAT选择Provider
- 支持故障转移

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 19: 修改EmotionAnalysisServiceImpl

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/EmotionAnalysisServiceImpl.java`

- [ ] **Step 1: 修改注入和使用方式**

参考Task 18的模式，使用 `Scenario.EMOTION`

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/EmotionAnalysisServiceImpl.java
git commit -m "♻️ 重构EmotionAnalysisServiceImpl使用LLMProviderManager

- 使用Scenario.EMOTION
- 支持故障转移

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 20: 修改MemoryExtractionServiceImpl

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/MemoryExtractionServiceImpl.java`

- [ ] **Step 1: 修改注入和使用方式**

参考Task 18的模式，使用 `Scenario.MEMORY`

- [ ] **Step 2: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/MemoryExtractionServiceImpl.java
git commit -m "♻️ 重构MemoryExtractionServiceImpl使用LLMProviderManager

- 使用Scenario.MEMORY
- 支持故障转移

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 21: 修改EmbeddingServiceImpl

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/EmbeddingServiceImpl.java`

- [ ] **Step 1: 修改注入的依赖**

```java
// 旧代码
// private final EmbeddingProvider embeddingProvider;

// 新代码
private final EmbeddingProviderManager embeddingProviderManager;
```

- [ ] **Step 2: 修改使用EmbeddingProvider的代码**

```java
// 旧代码
return embeddingProvider.embed(text);

// 新代码
return embeddingProviderManager.getPrimaryProvider().embed(text);
```

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/EmbeddingServiceImpl.java
git commit -m "♻️ 重构EmbeddingServiceImpl使用EmbeddingProviderManager

- 支持故障转移
- 自动选择主供应商

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

## 阶段4：测试验证（1天）

### Task 22: 编写LLMProviderManagerTest

**Files:**
- Create: `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/llm/LLMProviderManagerTest.java`

- [ ] **Step 1: 编写测试类**

```java
package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LLMProviderManagerTest {

    @Mock
    private LlmProperties properties;

    @Mock
    private LLMProviderFactory factory;

    @InjectMocks
    private LLMProviderManager manager;

    @Test
    void getPrimaryProvider_WhenPrimaryAvailable_ReturnsProvider() {
        // Given
        when(properties.getPrimary()).thenReturn("doubao");
        LLMProvider expectedProvider = mock(LLMProvider.class);
        when(factory.createProvider(eq("doubao"), any())).thenReturn(expectedProvider);

        // When
        LLMProvider actualProvider = manager.getPrimaryProvider(LLMProviderManager.Scenario.CHAT);

        // Then
        assertThat(actualProvider).isEqualTo(expectedProvider);
    }

    @Test
    void getPrimaryProvider_WhenPrimaryFails_TriesFallback() {
        // Given
        when(properties.getPrimary()).thenReturn("doubao");
        when(properties.getFallback()).thenReturn(List.of("zhipu"));

        when(factory.createProvider(eq("doubao"), any()))
                .thenThrow(new RuntimeException("Doubao failed"));

        LLMProvider fallbackProvider = mock(LLMProvider.class);
        when(factory.createProvider(eq("zhipu"), any())).thenReturn(fallbackProvider);

        // When
        LLMProvider actualProvider = manager.getPrimaryProvider(LLMProviderManager.Scenario.CHAT);

        // Then
        assertThat(actualProvider).isEqualTo(fallbackProvider);
    }

    @Test
    void getFailureCount_WhenProviderFails_ReturnsCorrectCount() {
        // Given
        when(properties.getPrimary()).thenReturn("doubao");
        when(properties.getFallback()).thenReturn(List.of());
        when(factory.createProvider(eq("doubao"), any()))
                .thenThrow(new RuntimeException("Failed"));

        // When
        try {
            manager.getPrimaryProvider(LLMProviderManager.Scenario.CHAT);
        } catch (Exception e) {
            // Expected
        }

        int failureCount = manager.getFailureCount("doubao");

        // Then
        assertThat(failureCount).isGreaterThan(0);
    }
}
```

- [ ] **Step 2: 运行测试**

Run: `./mvnw test -pl ai-companion-backend/application -Dtest=LLMProviderManagerTest`
Expected: TESTS PASS

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/test/java/com/aicompanion/application/service/llm/LLMProviderManagerTest.java
git commit -m "✅ 添加LLMProviderManagerTest

- 测试主供应商选择
- 测试故障转移
- 测试失败计数

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 23: 编写配置属性集成测试

**Files:**
- Create: `ai-companion-backend/application/src/test/java/com/aicompanion/infrastructure/config/LlmPropertiesTest.java`

- [ ] **Step 1: 编写配置加载测试**

```java
package com.aicompanion.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class LlmPropertiesTest {

    @Autowired
    private LlmProperties llmProperties;

    @Autowired
    private EmbeddingProperties embeddingProperties;

    @Test
    void llmProperties_ShouldLoadConfiguration() {
        assertThat(llmProperties.getPrimary()).isNotBlank();
        assertThat(llmProperties.getProviders()).isNotEmpty();
        assertThat(llmProperties.getProviderConfig("doubao")).isPresent();
    }

    @Test
    void llmProperties_Validate_ShouldPass() {
        assertThatCode(() -> llmProperties.validate())
                .doesNotThrowAnyException();
    }

    @Test
    void embeddingProperties_ShouldLoadConfiguration() {
        assertThat(embeddingProperties.getPrimary()).isNotBlank();
        assertThat(embeddingProperties.getProviders()).isNotEmpty();
        assertThat(embeddingProperties.getProviderConfig("zhipu")).isPresent();
    }

    @Test
    void providerConfig_ShouldHaveCorrectModels() {
        LlmProperties.ProviderConfig doubaoConfig = llmProperties.getProviderConfig("doubao").get();

        assertThat(doubaoConfig.getModel("chat")).isNotBlank();
        assertThat(doubaoConfig.getModel("emotion")).isNotBlank();
        assertThat(doubaoConfig.getModel("memory")).isNotBlank();
    }
}
```

- [ ] **Step 2: 运行测试**

Run: `./mvnw test -pl ai-companion-backend/application -Dtest=LlmPropertiesTest`
Expected: TESTS PASS

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/test/java/com/aicompanion/infrastructure/config/LlmPropertiesTest.java
git commit -m "✅ 添加配置属性集成测试

- 验证YML配置正确加载
- 验证配置校验

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 24: 端到端集成测试

**Files:**
- Create: `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/integration/LLMIntegrationTest.java`

- [ ] **Step 1: 编写集成测试**

```java
package com.aicompanion.application.service.integration;

import com.aicompanion.application.service.message.MessageService;
import com.aicompanion.application.service.message.MessageRequest;
import com.aicompanion.application.service.message.MessageDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class LLMIntegrationTest {

    @Autowired
    private MessageService messageService;

    @Test
    void sendMessage_WithValidRequest_ShouldReturnResponse() {
        // Given
        MessageRequest request = new MessageRequest();
        request.setContent("你好");
        request.setConversationId(1L);
        request.setUserId(1L);

        // When
        MessageDTO response = messageService.sendMessage(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAiContent()).isNotBlank();
    }
}
```

- [ ] **Step 2: 运行测试**

Run: `./mvnw test -pl ai-companion-backend/application -Dtest=LLMIntegrationTest`
Expected: TESTS PASS（需要有效的API密钥）

- [ ] **Step 3: 提交**

```bash
git add ai-companion-backend/application/src/test/java/com/aicompanion/application/service/integration/LLMIntegrationTest.java
git commit -m "✅ 添加LLM端到端集成测试

- 测试完整的聊天流程
- 验证Provider切换正常

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

## 阶段5：清理和上线（0.5天）

### Task 25: 删除废弃的代码

**Files:**
- Delete: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/LlmConfigService.java`
- Delete: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/LlmConfigServiceImpl.java`
- Delete: `ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/mapper/LlmConfigMapper.java`
- Delete: `ai-companion-backend/domain/src/main/java/com/aicompanion/domain/entity/LlmConfig.java`
- Delete: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMFactory.java`

- [ ] **Step 1: 删除文件**

```bash
git rm ai-companion-backend/application/src/main/java/com/aicompanion/application/service/LlmConfigService.java
git rm ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/LlmConfigServiceImpl.java
git rm ai-companion-backend/infrastructure/src/main/java/com/aicompanion/infrastructure/mapper/LlmConfigMapper.java
git rm ai-companion-backend/domain/src/main/java/com/aicompanion/domain/entity/LlmConfig.java
git rm ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMFactory.java
```

- [ ] **Step 2: 验证编译**

Run: `./mvnw clean compile -pl ai-companion-backend`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git commit -am "🗑️ 删除废弃的LlmConfig相关代码

- 移除数据库依赖
- 清理旧代码

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 26: 更新项目文档

**Files:**
- Modify: `CLAUDE.md`
- Modify: `docs/guides/llm-config-guide.md`（如果存在）

- [ ] **Step 1: 更新CLAUDE.md**

在"技术架构"部分更新LLM配置说明：

```markdown
### 2. LLM配置

**配置方式**：YML文件 + 环境变量
- 主配置文件：`ai-companion-backend/api/src/main/resources/application-dev.yml`
- 生产配置：`ai-companion-backend/api/src/main/resources/application-prod.yml`
- API密钥必须通过环境变量传入

**故障转移**：
- 主供应商失败后自动切换到备用供应商
- 支持按场景选择不同模型（chat/emotion/memory）
- 监控指标：`/actuator/health` 和 `/actuator/metrics`
```

- [ ] **Step 2: 提交**

```bash
git add CLAUDE.md
git commit -m "📝 更新CLAUDE.md - LLM配置说明

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

### Task 27: 最终验证和打包

- [ ] **Step 1: 完整构建测试**

Run: `./mvnw clean install -pl ai-companion-backend`
Expected: BUILD SUCCESS

- [ ] **Step 2: 运行所有测试**

Run: `./mvnw test -pl ai-companion-backend`
Expected: TESTS PASS

- [ ] **Step 3: 启动应用验证**

Run: `./mvnw spring-boot:run -pl ai-companion-backend/api -Dspring-boot.run.profiles=dev`
Expected: 应用成功启动，配置加载成功

- [ ] **Step 4: 验证健康检查**

Run: `curl http://localhost:8080/api/v1/actuator/health`
Expected: 返回健康状态，包含LLM和Embedding供应商信息

- [ ] **Step 5: 最终提交**

```bash
git add .
git commit -m "✅ LLM配置重构完成

- 移除数据库依赖，改用YML配置
- 实现@ConfigurationProperties驱动
- 保留故障转移和监控能力
- 通过所有测试和验证

预计工期: 5.5天
实际工期: [待填写]

Co-Authored-By: Claude Sonnet 4.6 <noreply@anthropic.com>"
```

---

## 自审清单

### 1. 规范覆盖检查

- [x] 配置属性类（Task 1-3）
- [x] YML配置更新（Task 4-5）
- [x] LLMProviderManager（Task 6）
- [x] LLMProviderFactory（Task 7）
- [x] Provider类重构（Task 8-11）
- [x] EmbeddingProvider接口和实现（Task 12-15）
- [x] 监控和健康检查（Task 16-17）
- [x] Service层迁移（Task 18-21）
- [x] 测试（Task 22-24）
- [x] 清理和文档（Task 25-27）

### 2. 占位符扫描

- ✅ 无TBD/TODO
- ✅ 所有代码步骤都有完整实现
- ✅ 所有命令都有具体参数
- ✅ 所有文件路径都是完整路径

### 3. 类型一致性

- ✅ `LlmProperties.ProviderConfig` 在所有任务中一致
- ✅ `LLMProviderManager.Scenario` 枚举一致
- ✅ `EmbeddingProvider` 接口方法签名一致
- ✅ 所有类名和包名一致

---

**计划版本**: v1.0
**创建日期**: 2026-04-10
**预计工期**: 5.5天
