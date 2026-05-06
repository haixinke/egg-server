# 豆包大模型集成实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 AI 聊天、情绪分析、Embedding 三个场景全部切换到豆包大模型

**Architecture:** 新增 DoubaoLLMProvider 和 DoubaoEmbeddingProvider 两个 @Component，复用 QwenLLMProvider 的 WebClient + OpenAI 兼容 API 模式。通过 @Primary 切换默认 Provider，保留智谱/通义作为备用。

**Tech Stack:** Java 17, Spring Boot 3.1, WebClient, Jackson, 火山方舟 OpenAI 兼容 API

---

## 文件结构

### 新增文件
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java` — 豆包聊天 LLM Provider
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProvider.java` — 豆包 Embedding Provider
- `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/llm/DoubaoLLMProviderTest.java` — 豆包 LLM 单元测试
- `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProviderTest.java` — 豆包 Embedding 单元测试

### 修改文件
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/QwenLLMProvider.java` — 移除 @Primary
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMFactory.java` — 增加 doubao 分支 + DoubaoDynamicProvider
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/config/EmotionAnalysisProperties.java` — 增加 provider 字段和 doubao 嵌套配置
- `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/emotion/LLMEmotionAnalyzer.java` — 通过 LLMFactory 按 provider 名获取 LLM
- `ai-companion-backend/api/src/main/resources/application.yml` — 增加豆包配置段
- `ai-companion-backend/sql/02-init-llm-config.sql` — 增加豆包初始配置数据

---

### Task 1: DoubaoLLMProvider 实现

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java`

- [ ] **Step 1: 创建 DoubaoLLMProvider**

参考 `QwenLLMProvider.java` 的结构，创建豆包 Provider。关键差异：
- Bean 名称：`@Component("doubaoLLMProvider")`，标注 `@Primary`
- API URL：`https://ark.cn-beijing.volces.com/api/v3/chat/completions`
- `getProviderName()` 返回 `"doubao"`
- 支持通过构造器参数指定 model（用于区分聊天模型和情绪分析模型）

```java
package com.aicompanion.application.service.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.stream.Stream;

/**
 * 豆包（Doubao）LLM Provider实现
 * <p>
 * 对接火山方舟 OpenAI 兼容 API
 * API文档：https://www.volcengine.com/docs/82379/1330626
 *
 * @author AI Companion Team
 */
@Slf4j
@Component("doubaoLLMProvider")
@Primary
public class DoubaoLLMProvider implements LLMProvider {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${llm.doubao.api-key:}")
    private String apiKey;

    @Value("${llm.doubao.api-url:https://ark.cn-beijing.volces.com/api/v3/chat/completions}")
    private String apiUrl;

    @Value("${llm.doubao.chat-model:doubao-pro-32k}")
    private String model;

    @Value("${llm.doubao.temperature:0.7}")
    private Double temperature;

    @Value("${llm.doubao.max-tokens:1024}")
    private Integer maxTokens;

    @Value("${llm.doubao.top-p:0.9}")
    private Double topP;

    @Value("${llm.doubao.timeout:30}")
    private int timeoutSeconds;

    public DoubaoLLMProvider(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        if (!isAvailable()) {
            throw LLMException.apiUnavailable("豆包 LLM服务不可用：API Key未配置");
        }

        try {
            String requestBody = buildRequestBody(request);

            if (log.isDebugEnabled()) {
                log.debug("===== 豆包 LLM请求开始 =====");
                log.debug("model={}, temperature={}, maxTokens={}, topP={}",
                        request.getModel() != null ? request.getModel() : this.model,
                        request.getTemperature() != null ? request.getTemperature() : this.temperature,
                        request.getMaxTokens() != null ? request.getMaxTokens() : this.maxTokens,
                        request.getTopP() != null ? request.getTopP() : this.topP);
                log.debug("===== 豆包 LLM请求结束 =====");
            }

            long apiStart = System.currentTimeMillis();
            String responseBody = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(java.time.Duration.ofSeconds(timeoutSeconds));
            long elapsed = System.currentTimeMillis() - apiStart;

            log.info("[PERF]     豆包 LLM API调用(model={}): {}ms",
                    request.getModel() != null ? request.getModel() : this.model, elapsed);

            if (responseBody == null || responseBody.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空响应");
            }

            return parseResponse(responseBody);

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包 Chat API失败", e);
            throw LLMException.networkError("调用豆包 Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        throw new UnsupportedOperationException("流式调用暂未实现");
    }

    @Override
    public String getProviderName() {
        return "doubao";
    }

    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank();
    }

    private String buildRequestBody(LLMRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.getModel() != null ? request.getModel() : this.model);

            ArrayNode messages = root.putArray("messages");
            for (LLMMessage msg : request.getMessages()) {
                ObjectNode msgNode = messages.addObject();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
            }

            root.put("temperature",
                    request.getTemperature() != null ? request.getTemperature() : this.temperature);
            root.put("max_tokens",
                    request.getMaxTokens() != null ? request.getMaxTokens() : this.maxTokens);
            root.put("top_p",
                    request.getTopP() != null ? request.getTopP() : this.topP);
            root.put("stream", false);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求JSON失败", e);
        }
    }

    private LLMResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.has("error")) {
                JsonNode error = root.get("error");
                String code = error.has("code") ? error.get("code").asText() : "unknown";
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                log.error("豆包 API错误: code={}, message={}", code, message);
                throw mapApiError(code, message);
            }

            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw LLMException.invalidResponse("响应中没有选择项");
            }

            JsonNode firstChoice = choices.get(0);
            JsonNode message = firstChoice.get("message");
            String content = message != null && message.has("content")
                    ? message.get("content").asText() : null;
            String finishReason = firstChoice.has("finish_reason")
                    ? firstChoice.get("finish_reason").asText() : null;

            LLMResponse.Usage usage = null;
            if (root.has("usage")) {
                JsonNode usageNode = root.get("usage");
                usage = LLMResponse.Usage.builder()
                        .promptTokens(usageNode.has("prompt_tokens") ? usageNode.get("prompt_tokens").asInt() : null)
                        .completionTokens(usageNode.has("completion_tokens") ? usageNode.get("completion_tokens").asInt() : null)
                        .totalTokens(usageNode.has("total_tokens") ? usageNode.get("total_tokens").asInt() : null)
                        .build();
            }

            String responseModel = root.has("model") ? root.get("model").asText() : this.model;

            return LLMResponse.builder()
                    .content(content)
                    .model(responseModel)
                    .usage(usage)
                    .finishReason(finishReason)
                    .build();

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析豆包 API响应失败: {}", responseBody, e);
            throw LLMException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }

    private LLMException mapApiError(String code, String message) {
        return switch (code) {
            case "InvalidApiKey", "AuthenticationError" -> LLMException.authFailed(message);
            case "RateLimitExceeded", "QuotaExhausted" -> LLMException.rateLimitExceeded(message);
            case "InsufficientQuota" -> LLMException.insufficientQuota(message);
            default -> LLMException.apiError("API错误[" + code + "]: " + message);
        };
    }
}
```

- [ ] **Step 2: 移除 QwenLLMProvider 的 @Primary 标注**

在 `QwenLLMProvider.java:9` 删除 `@Primary` 注解和 `import org.springframework.context.annotation.Primary`。

- [ ] **Step 3: 编译验证**

Run: `cd ai-companion-backend && ./mvnw compile -pl application -am` (dangerouslyDisableSandbox: true)
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/DoubaoLLMProvider.java
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/QwenLLMProvider.java
git commit -m "feat: 新增豆包LLM Provider（DoubaoLLMProvider），移除QwenLLMProvider的@Primary"
```

---

### Task 2: DoubaoLLMProvider 单元测试

**Files:**
- Create: `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/llm/DoubaoLLMProviderTest.java`

- [ ] **Step 1: 编写单元测试**

参考 `ZhipuLLMProviderTest.java` 的模式，使用 `ReflectionTestUtils` 设置字段值避免真实 API 调用。

```java
package com.aicompanion.application.service.llm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DoubaoLLMProvider 单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("DoubaoLLMProvider 单元测试")
class DoubaoLLMProviderTest {

    private DoubaoLLMProvider provider;

    @BeforeEach
    void setUp() {
        provider = new DoubaoLLMProvider(
                org.springframework.web.reactive.function.client.WebClient.builder(),
                new com.fasterxml.jackson.databind.ObjectMapper()
        );
    }

    @Test
    @DisplayName("应该返回doubao作为提供商名称")
    void getProviderName_shouldReturnDoubao() {
        assertThat(provider.getProviderName()).isEqualTo("doubao");
    }

    @Test
    @DisplayName("API Key未配置时isAvailable应返回false")
    void isAvailable_noApiKey_shouldReturnFalse() {
        ReflectionTestUtils.setField(provider, "apiKey", "");
        assertThat(provider.isAvailable()).isFalse();
    }

    @Test
    @DisplayName("API Key配置后isAvailable应返回true")
    void isAvailable_withApiKey_shouldReturnTrue() {
        ReflectionTestUtils.setField(provider, "apiKey", "test-api-key");
        assertThat(provider.isAvailable()).isTrue();
    }

    @Test
    @DisplayName("chat请求为null时应抛出异常")
    void chat_nullRequest_shouldThrowException() {
        assertThatThrownBy(() -> provider.chat(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("请求和消息列表不能为空");
    }

    @Test
    @DisplayName("chat消息列表为空时应抛出异常")
    void chat_emptyMessages_shouldThrowException() {
        LLMRequest request = LLMRequest.builder()
                .model("doubao-pro-32k")
                .messages(List.of())
                .build();

        assertThatThrownBy(() -> provider.chat(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("请求和消息列表不能为空");
    }

    @Test
    @DisplayName("API Key未配置时chat应抛出异常")
    void chat_noApiKey_shouldThrowException() {
        ReflectionTestUtils.setField(provider, "apiKey", "");
        LLMRequest request = LLMRequest.builder()
                .model("doubao-pro-32k")
                .messages(List.of(LLMMessage.user("你好")))
                .build();

        assertThatThrownBy(() -> provider.chat(request))
                .isInstanceOf(LLMException.class)
                .hasMessageContaining("API Key未配置");
    }

    @Test
    @DisplayName("chatStream应抛出UnsupportedOperationException")
    void chatStream_shouldThrowUnsupportedOperationException() {
        LLMRequest request = LLMRequest.builder()
                .model("doubao-pro-32k")
                .messages(List.of(LLMMessage.user("你好")))
                .build();

        assertThatThrownBy(() -> provider.chatStream(request))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("流式调用暂未实现");
    }
}
```

- [ ] **Step 2: 运行测试**

Run: `cd ai-companion-backend && ./mvnw test -pl application -Dtest=DoubaoLLMProviderTest` (dangerouslyDisableSandbox: true)
Expected: All tests PASS

- [ ] **Step 3: Commit**

```bash
git add ai-companion-backend/application/src/test/java/com/aicompanion/application/service/llm/DoubaoLLMProviderTest.java
git commit -m "test: 新增DoubaoLLMProvider单元测试"
```

---

### Task 3: DoubaoEmbeddingProvider 实现

**Files:**
- Create: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProvider.java`

- [ ] **Step 1: 创建 DoubaoEmbeddingProvider**

使用 WebClient 调用火山方舟 OpenAI 兼容 Embedding API（不引入火山方舟 SDK），参考 `ZhipuEmbeddingProvider` 的接口契约。

```java
package com.aicompanion.application.service.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Arrays;

/**
 * 豆包（Doubao）Embedding Provider实现
 * <p>
 * 对接火山方舟 OpenAI 兼容 Embedding API
 * API文档：https://www.volcengine.com/docs/82379/1521766
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@Primary
public class DoubaoEmbeddingProvider implements EmbeddingService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${embedding.doubao.api-key:}")
    private String apiKey;

    @Value("${embedding.doubao.api-url:https://ark.cn-beijing.volces.com/api/v3/embeddings}")
    private String apiUrl;

    @Value("${embedding.doubao.model:doubao-embedding-large-text-250515}")
    private String model;

    private static final int DIMENSION = 1024;

    @Value("${embedding.doubao.timeout:30}")
    private int timeoutSeconds;

    public DoubaoEmbeddingProvider(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    @Override
    public float[] embed(String text) throws EmbeddingException {
        validateText(text);

        if (!isAvailable()) {
            throw EmbeddingException.apiError("豆包 Embedding服务不可用：API Key未配置");
        }

        try {
            String requestBody = buildRequestBody(new String[]{text});

            log.info("调用豆包 Embedding API: model={}, dimensions={}", model, DIMENSION);

            long apiStart = System.currentTimeMillis();
            String responseBody = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(java.time.Duration.ofSeconds(timeoutSeconds));
            long elapsed = System.currentTimeMillis() - apiStart;

            log.info("[PERF]     豆包 Embedding API调用: {}ms", elapsed);

            return parseSingleResponse(responseBody);

        } catch (EmbeddingException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包 Embedding API失败", e);
            throw EmbeddingException.apiError("调用豆包 Embedding API失败: " + e.getMessage());
        }
    }

    @Override
    public float[][] embedBatch(String[] texts) throws EmbeddingException {
        if (texts == null || texts.length == 0) {
            throw new IllegalArgumentException("文本列表不能为空");
        }

        validateText(texts[0]);

        if (!isAvailable()) {
            throw EmbeddingException.apiError("豆包 Embedding服务不可用：API Key未配置");
        }

        try {
            String requestBody = buildRequestBody(texts);

            log.info("调用豆包 Embedding API（批量）: model={}, count={}, dimensions={}", model, texts.length, DIMENSION);

            long apiStart = System.currentTimeMillis();
            String responseBody = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(java.time.Duration.ofSeconds(timeoutSeconds));
            long elapsed = System.currentTimeMillis() - apiStart;

            log.info("[PERF]     豆包 Embedding API批量调用: {}ms", elapsed);

            return parseBatchResponse(responseBody, texts.length);

        } catch (EmbeddingException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用豆包 Embedding API失败", e);
            throw EmbeddingException.apiError("调用豆包 Embedding API失败: " + e.getMessage());
        }
    }

    @Override
    public int getDimension() {
        return DIMENSION;
    }

    @Override
    public boolean isAvailable() {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("豆包 Embedding API Key未配置");
            return false;
        }
        return true;
    }

    private String buildRequestBody(String[] texts) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", model);

            ArrayNode input = root.putArray("input");
            for (String text : texts) {
                input.add(text);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建Embedding请求JSON失败", e);
        }
    }

    private float[] parseSingleResponse(String responseBody) throws EmbeddingException {
        JsonNode root = parseResponseBody(responseBody);
        JsonNode data = root.get("data");

        if (data == null || data.isEmpty()) {
            throw EmbeddingException.invalidResponse("响应数据为空");
        }

        JsonNode firstItem = data.get(0);
        JsonNode embeddingNode = firstItem.get("embedding");
        if (embeddingNode == null || !embeddingNode.isArray()) {
            throw EmbeddingException.invalidResponse("嵌入向量为空");
        }

        return convertToFloatArray(embeddingNode);
    }

    private float[][] parseBatchResponse(String responseBody, int expectedCount) throws EmbeddingException {
        JsonNode root = parseResponseBody(responseBody);
        JsonNode data = root.get("data");

        if (data == null || data.isEmpty()) {
            throw EmbeddingException.invalidResponse("响应数据为空");
        }

        if (data.size() != expectedCount) {
            throw EmbeddingException.invalidResponse(
                    String.format("返回的嵌入数量(%d)与请求数量(%d)不匹配", data.size(), expectedCount)
            );
        }

        float[][] embeddings = new float[expectedCount][];
        for (int i = 0; i < expectedCount; i++) {
            JsonNode embeddingNode = data.get(i).get("embedding");
            embeddings[i] = convertToFloatArray(embeddingNode);
        }

        return embeddings;
    }

    private JsonNode parseResponseBody(String responseBody) throws EmbeddingException {
        if (responseBody == null || responseBody.isBlank()) {
            throw EmbeddingException.invalidResponse("响应为空");
        }

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.has("error")) {
                JsonNode error = root.get("error");
                String message = error.has("message") ? error.get("message").asText() : "未知错误";
                throw EmbeddingException.apiError("豆包 Embedding API错误: " + message);
            }

            return root;
        } catch (EmbeddingException e) {
            throw e;
        } catch (Exception e) {
            throw EmbeddingException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }

    private void validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("输入文本不能为空");
        }
        if (text.length() > 8192) {
            throw new IllegalArgumentException("输入文本长度不能超过8192字符");
        }
    }

    private float[] convertToFloatArray(JsonNode embeddingNode) {
        float[] embedding = new float[embeddingNode.size()];
        for (int i = 0; i < embeddingNode.size(); i++) {
            embedding[i] = (float) embeddingNode.get(i).asDouble();
        }
        return embedding;
    }
}
```

- [ ] **Step 2: 编译验证**

Run: `cd ai-companion-backend && ./mvnw compile -pl application -am` (dangerouslyDisableSandbox: true)
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProvider.java
git commit -m "feat: 新增豆包Embedding Provider（DoubaoEmbeddingProvider）"
```

---

### Task 4: DoubaoEmbeddingProvider 单元测试

**Files:**
- Create: `ai-companion-backend/application/src/test/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProviderTest.java`

- [ ] **Step 1: 编写单元测试**

```java
package com.aicompanion.application.service.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DoubaoEmbeddingProvider 单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("DoubaoEmbeddingProvider 单元测试")
class DoubaoEmbeddingProviderTest {

    private DoubaoEmbeddingProvider provider;

    @BeforeEach
    void setUp() {
        provider = new DoubaoEmbeddingProvider(
                org.springframework.web.reactive.function.client.WebClient.builder(),
                new com.fasterxml.jackson.databind.ObjectMapper()
        );
    }

    @Nested
    @DisplayName("基础功能测试")
    class BasicFunctionalityTests {

        @Test
        @DisplayName("获取向量维度返回1024")
        void getDimension_returns1024() {
            assertThat(provider.getDimension()).isEqualTo(1024);
        }

        @Test
        @DisplayName("API Key已配置时isAvailable返回true")
        void isAvailable_withApiKey_returnsTrue() {
            ReflectionTestUtils.setField(provider, "apiKey", "test-api-key");
            assertThat(provider.isAvailable()).isTrue();
        }

        @Test
        @DisplayName("API Key未配置时isAvailable返回false")
        void isAvailable_noApiKey_returnsFalse() {
            ReflectionTestUtils.setField(provider, "apiKey", "");
            assertThat(provider.isAvailable()).isFalse();
        }

        @Test
        @DisplayName("embed方法-空文本抛出异常")
        void embed_nullText_throwsException() {
            assertThatThrownBy(() -> provider.embed(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("输入文本不能为空");
        }

        @Test
        @DisplayName("embed方法-空白文本抛出异常")
        void embed_blankText_throwsException() {
            assertThatThrownBy(() -> provider.embed("   "))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("输入文本不能为空");
        }

        @Test
        @DisplayName("embed方法-超长文本抛出异常")
        void embed_tooLongText_throwsException() {
            String longText = "a".repeat(8193);
            assertThatThrownBy(() -> provider.embed(longText))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("输入文本长度不能超过8192字符");
        }

        @Test
        @DisplayName("embedBatch方法-空数组抛出异常")
        void embedBatch_emptyArray_throwsException() {
            assertThatThrownBy(() -> provider.embedBatch(new String[0]))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("文本列表不能为空");
        }

        @Test
        @DisplayName("embedBatch方法-null数组抛出异常")
        void embedBatch_nullArray_throwsException() {
            assertThatThrownBy(() -> provider.embedBatch(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("文本列表不能为空");
        }
    }

    @Nested
    @DisplayName("API调用测试")
    class APICallTests {

        @Test
        @DisplayName("embed方法-API Key未配置时抛出异常")
        void embed_noApiKey_throwsException() {
            ReflectionTestUtils.setField(provider, "apiKey", "");

            assertThatThrownBy(() -> provider.embed("测试"))
                    .isInstanceOf(EmbeddingException.class)
                    .hasMessageContaining("API Key未配置");
        }

        @Test
        @DisplayName("embedBatch方法-API Key未配置时抛出异常")
        void embedBatch_noApiKey_throwsException() {
            ReflectionTestUtils.setField(provider, "apiKey", "");

            assertThatThrownBy(() -> provider.embedBatch(new String[]{"文本1", "文本2"}))
                    .isInstanceOf(EmbeddingException.class)
                    .hasMessageContaining("API Key未配置");
        }
    }
}
```

- [ ] **Step 2: 运行测试**

Run: `cd ai-companion-backend && ./mvnw test -pl application -Dtest=DoubaoEmbeddingProviderTest` (dangerouslyDisableSandbox: true)
Expected: All tests PASS

- [ ] **Step 3: Commit**

```bash
git add ai-companion-backend/application/src/test/java/com/aicompanion/application/service/embedding/DoubaoEmbeddingProviderTest.java
git commit -m "test: 新增DoubaoEmbeddingProvider单元测试"
```

---

### Task 5: LLMFactory 增加 doubao 分支

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMFactory.java:202-209`

- [ ] **Step 1: 在 createProvider() 的 switch 中增加 doubao 分支**

在 `LLMFactory.java` 的 `createProvider` 方法（约第 203 行）中增加 `case "doubao"` 分支。同时新增内部私有类 `DoubaoDynamicProvider`（真正的 API 调用，参考外部 `DoubaoLLMProvider` 的实现模式，但接收 `LlmConfig` 参数）。

在 `createProvider` 方法中修改 switch：

```java
private LLMProvider createProvider(LlmConfig config) {
    return switch (config.getProvider().toLowerCase()) {
        case "zhipu" -> new ZhipuLLMProvider(config);
        case "kimi" -> new KimiLLMProvider(config);
        case "qwen" -> new QwenLLMProvider(config);
        case "doubao" -> new DoubaoDynamicProvider(config);
        default -> throw new IllegalArgumentException("不支持的Provider: " + config.getProvider());
    };
}
```

新增内部类（放在 `QwenLLMProvider` 内部类之后）：

```java
/**
 * 豆包 LLM Provider（字节跳动火山方舟）
 */
@NoArgsConstructor
@AllArgsConstructor
private static class DoubaoDynamicProvider implements LLMProvider {
    private LlmConfig config;
    private static final String DEFAULT_API_URL = "https://ark.cn-beijing.volces.com/api/v3/chat/completions";
    private static final ObjectMapper objectMapper = new ObjectMapper();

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
            String apiUrl = config.getApiUrl() != null ? config.getApiUrl() : DEFAULT_API_URL;
            String requestBody = buildRequestBody(request);

            WebClient webClient = WebClient.builder().build();
            String responseBody = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(java.time.Duration.ofSeconds(30));

            if (responseBody == null || responseBody.isBlank()) {
                throw LLMException.invalidResponse("豆包 API返回空响应");
            }

            return parseResponse(responseBody);

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            throw LLMException.networkError("调用豆包 Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        throw new UnsupportedOperationException("流式调用暂未实现");
    }

    private String buildRequestBody(LLMRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.getModel() != null ? request.getModel() : config.getModelName());

            ArrayNode messages = root.putArray("messages");
            for (LLMMessage msg : request.getMessages()) {
                ObjectNode msgNode = messages.addObject();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
            }

            root.put("temperature", request.getTemperature() != null ? request.getTemperature() : config.getTemperature().doubleValue());
            root.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens());
            root.put("stream", false);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求JSON失败", e);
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

            return LLMResponse.builder()
                    .content(content)
                    .model(config.getModelName())
                    .finishReason("stop")
                    .build();
        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            throw LLMException.invalidResponse("解析响应失败: " + e.getMessage());
        }
    }
}
```

注意：需要在 `LLMFactory.java` 顶部添加 import：
```java
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.web.reactive.function.client.WebClient;
```

- [ ] **Step 2: 编译验证**

Run: `cd ai-companion-backend && ./mvnw compile -pl application -am` (dangerouslyDisableSandbox: true)
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/llm/LLMFactory.java
git commit -m "feat: LLMFactory增加doubao分支，新增DoubaoDynamicProvider内部类"
```

---

### Task 6: 情绪分析配置与改造

**Files:**
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/config/EmotionAnalysisProperties.java`
- Modify: `ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/emotion/LLMEmotionAnalyzer.java`

- [ ] **Step 1: 修改 EmotionAnalysisProperties**

在 `EmotionAnalysisProperties.java` 的 `LlmConfig` 内部类中增加 `provider` 字段和 `doubao` 嵌套配置。

将 `LlmConfig` 改为：

```java
@Data
public static class LlmConfig {
    /**
     * 情绪分析使用的 LLM 提供商（zhipu | doubao）
     */
    private String provider = "doubao";

    /**
     * 智谱AI配置（向后兼容，当 provider=zhipu 时使用）
     */
    private String model = "glm-4-flash";
    private double temperature = 0.1;
    private int maxTokens = 200;
    private int timeoutMs = 1500;

    /**
     * 豆包配置（当 provider=doubao 时使用）
     */
    private DoubaoConfig doubao = new DoubaoConfig();

    /**
     * LLM分析置信度过低时的降级阈值
     */
    private double fallbackConfidenceThreshold = 0.3;

    /**
     * 根据当前 provider 配置获取实际使用的模型名
     */
    public String getEffectiveModel() {
        if ("doubao".equalsIgnoreCase(provider)) {
            return doubao.getModel();
        }
        return model;
    }

    /**
     * 根据当前 provider 配置获取实际使用的温度参数
     */
    public double getEffectiveTemperature() {
        if ("doubao".equalsIgnoreCase(provider)) {
            return doubao.getTemperature();
        }
        return temperature;
    }

    /**
     * 根据当前 provider 配置获取实际使用的 maxTokens
     */
    public int getEffectiveMaxTokens() {
        if ("doubao".equalsIgnoreCase(provider)) {
            return doubao.getMaxTokens();
        }
        return maxTokens;
    }

    /**
     * 根据当前 provider 配置获取实际使用的超时时间
     */
    public int getEffectiveTimeoutMs() {
        if ("doubao".equalsIgnoreCase(provider)) {
            return doubao.getTimeoutMs();
        }
        return timeoutMs;
    }
}

@Data
public static class DoubaoConfig {
    private String model = "doubao-lite-32k";
    private double temperature = 0.1;
    private int maxTokens = 200;
    private int timeoutMs = 1500;
}
```

- [ ] **Step 2: 修改 LLMEmotionAnalyzer**

将 `LLMEmotionAnalyzer` 改为通过 `LLMFactory` 获取 Provider，而非直接注入单一 Provider。

修改构造器注入：

```java
// 修改前
private final LLMProvider llmProvider;
public LLMEmotionAnalyzer(LLMProvider llmProvider, ...) { ... }

// 修改后
private final LLMFactory llmFactory;
public LLMEmotionAnalyzer(LLMFactory llmFactory, ...) { ... }
```

修改 `analyze()` 方法中的 LLM 调用（约第 75-86 行）：

```java
// 修改前
EmotionAnalysisProperties.LlmConfig llmConfig = properties.getLlm();
LLMRequest request = LLMRequest.builder()
        .model(llmConfig.getModel())
        .temperature(llmConfig.getTemperature())
        .maxTokens(llmConfig.getMaxTokens())
        .build();
LLMResponse response = llmProvider.chat(request);

// 修改后
EmotionAnalysisProperties.LlmConfig llmConfig = properties.getLlm();
LLMProvider emotionLlmProvider = llmFactory.getProvider(llmConfig.getProvider());
LLMRequest request = LLMRequest.builder()
        .model(llmConfig.getEffectiveModel())
        .temperature(llmConfig.getEffectiveTemperature())
        .maxTokens(llmConfig.getEffectiveMaxTokens())
        .build();
long start = System.currentTimeMillis();
LLMResponse response = emotionLlmProvider.chat(request);
log.info("[PERF]     情绪分析-LLM API调用(provider={}, model={}): {}ms",
        llmConfig.getProvider(), llmConfig.getEffectiveModel(), System.currentTimeMillis() - start);
```

- [ ] **Step 3: 编译验证**

Run: `cd ai-companion-backend && ./mvnw compile -pl application -am` (dangerouslyDisableSandbox: true)
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/config/EmotionAnalysisProperties.java
git add ai-companion-backend/application/src/main/java/com/aicompanion/application/service/impl/emotion/LLMEmotionAnalyzer.java
git commit -m "feat: 情绪分析支持多LLM提供商，增加豆包配置选项"
```

---

### Task 7: 配置文件与 SQL 更新

**Files:**
- Modify: `ai-companion-backend/api/src/main/resources/application.yml`
- Modify: `ai-companion-backend/sql/02-init-llm-config.sql`

- [ ] **Step 1: 更新 application.yml**

在 `# LLM配置` 段（约第 126 行）之后、`# Embedding配置` 段之前，增加豆包配置：

```yaml
  # 豆包配置（主力模型）
  doubao:
    api-key: ${DOUBAO_API_KEY:}
    api-url: https://ark.cn-beijing.volces.com/api/v3/chat/completions
    chat-model: doubao-pro-32k
    emotion-model: doubao-lite-32k
    temperature: 0.7
    max-tokens: 1024
    top-p: 0.9
    timeout: 30
```

在 `# Embedding配置` 段（约第 143 行），增加豆包配置：

```yaml
embedding:
  zhipu:
    api-key: ${ZHIPU_API_KEY:}
    model: embedding-3
  # 豆包 Embedding 配置
  doubao:
    api-key: ${DOUBAO_API_KEY:}
    api-url: https://ark.cn-beijing.volces.com/api/v3/embeddings
    model: doubao-embedding-large-text-250515
    dimensions: 1024
```

更新情绪分析配置段（约第 163 行）：

```yaml
emotion:
  analyzer-type: hybrid
  llm:
    provider: doubao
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

- [ ] **Step 2: 更新 02-init-llm-config.sql**

在文件末尾追加豆包配置：

```sql
-- 插入豆包配置（字节跳动火山方舟，作为主配置）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'doubao',
    'doubao-pro-32k',
    'your_doubao_api_key_here',
    'https://ark.cn-beijing.volces.com/api/v3/chat/completions',
    5,
    4096,
    0.7,
    true,
    true,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 插入豆包Lite配置（用于情绪分析等轻量场景）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'doubao',
    'doubao-lite-32k',
    'your_doubao_api_key_here',
    'https://ark.cn-beijing.volces.com/api/v3/chat/completions',
    15,
    200,
    0.1,
    false,
    true,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);
```

同时将智谱AI配置的 `is_primary` 改为 `false`，`priority` 改为 `10`（在已有的 INSERT 语句中修改）。

- [ ] **Step 3: Commit**

```bash
git add ai-companion-backend/api/src/main/resources/application.yml
git add ai-companion-backend/sql/02-init-llm-config.sql
git commit -m "feat: 增加豆包配置段，更新LLM初始数据（豆包为主配置）"
```

---

### Task 8: 全量编译与测试验证

**Files:** 无新增/修改，验证性任务

- [ ] **Step 1: 全量编译**

Run: `cd ai-companion-backend && ./mvnw compile` (dangerouslyDisableSandbox: true)
Expected: BUILD SUCCESS

- [ ] **Step 2: 运行全部单元测试**

Run: `cd ai-companion-backend && ./mvnw test -pl application` (dangerouslyDisableSandbox: true)
Expected: All tests PASS

- [ ] **Step 3: 确认 .env 文件模板**

确保 `ai-companion-backend/.env` 中有豆包 API Key 的占位配置（如已有 DOUBAO_API_KEY 则跳过，否则添加注释说明）。
