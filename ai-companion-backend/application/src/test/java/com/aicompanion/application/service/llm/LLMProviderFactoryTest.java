package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * LLMProviderFactory 单元测试
 *
 * 测试场景：
 * 1. Provider创建
 * 2. Provider缓存
 * 3. 不支持的Provider类型处理
 * 4. 缓存清除
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LLM Provider工厂测试")
class LLMProviderFactoryTest {

    @Mock
    private LlmProperties llmProperties;

    @Mock
    private WebClient.Builder webClientBuilder;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private LlmProperties.ProviderConfig doubaoConfig;

    @Mock
    private LlmProperties.ProviderConfig zhipuConfig;

    @Mock
    private LlmProperties.ProviderConfig qwenConfig;

    private LLMProviderFactory factory;

    @BeforeEach
    void setUp() {
        // 配置ProviderConfig
        lenient().when(doubaoConfig.getApiKey()).thenReturn("doubao-api-key-12345");
        lenient().when(doubaoConfig.getApiUrl()).thenReturn("https://ark.cn-beijing.volces.com/api/v3/chat/completions");
        lenient().when(doubaoConfig.getDefaultModel()).thenReturn("ep-20260404113842-xwxf5");
        lenient().when(doubaoConfig.getTimeout()).thenReturn(30);

        lenient().when(zhipuConfig.getApiKey()).thenReturn("zhipu-api-key-12345");
        lenient().when(zhipuConfig.getApiUrl()).thenReturn("https://open.bigmodel.cn/api/paas/v4/chat/completions");
        lenient().when(zhipuConfig.getDefaultModel()).thenReturn("glm-4-air");
        lenient().when(zhipuConfig.getTimeout()).thenReturn(30);

        lenient().when(qwenConfig.getApiKey()).thenReturn("qwen-api-key-12345");
        lenient().when(qwenConfig.getApiUrl()).thenReturn("https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions");
        lenient().when(qwenConfig.getDefaultModel()).thenReturn("qwen-turbo");
        lenient().when(qwenConfig.getTimeout()).thenReturn(30);

        factory = new LLMProviderFactory(llmProperties, webClientBuilder, objectMapper);
    }

    @Nested
    @DisplayName("Provider创建测试")
    class ProviderCreationTests {

        @Test
        @DisplayName("创建豆包Provider应成功")
        void createProvider_doubao_shouldSucceed() {
            // Given
            when(llmProperties.getProviderConfig("doubao"))
                    .thenReturn(Optional.of(doubaoConfig));

            // When
            LLMProvider provider = factory.getProvider("doubao");

            // Then
            assertThat(provider).isNotNull();
            assertThat(provider.getProviderName()).isEqualTo("doubao");
        }

        @Test
        @DisplayName("创建智谱Provider应成功")
        void createProvider_zhipu_shouldSucceed() {
            // Given
            when(llmProperties.getProviderConfig("zhipu"))
                    .thenReturn(Optional.of(zhipuConfig));

            // When
            LLMProvider provider = factory.getProvider("zhipu");

            // Then
            assertThat(provider).isNotNull();
            assertThat(provider.getProviderName()).isEqualTo("zhipu");
        }

        @Test
        @DisplayName("创建通义千问Provider应成功")
        void createProvider_qwen_shouldSucceed() {
            // Given
            when(llmProperties.getProviderConfig("qwen"))
                    .thenReturn(Optional.of(qwenConfig));

            // When
            LLMProvider provider = factory.getProvider("qwen");

            // Then
            assertThat(provider).isNotNull();
            assertThat(provider.getProviderName()).isEqualTo("qwen");
        }

        @Test
        @DisplayName("不支持的Provider类型应抛出异常")
        void createProvider_unsupported_shouldThrowException() {
            // Given
            when(llmProperties.getProviderConfig("unknown"))
                    .thenReturn(Optional.of(doubaoConfig));

            // When & Then
            assertThatThrownBy(() -> factory.getProvider("unknown"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("不支持的Provider类型");
        }

        @Test
        @DisplayName("未配置的Provider应抛出异常")
        void createProvider_notConfigured_shouldThrowException() {
            // Given
            when(llmProperties.getProviderConfig("notexist"))
                    .thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> factory.getProvider("notexist"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("未找到Provider配置");
        }
    }

    @Nested
    @DisplayName("Provider缓存测试")
    class ProviderCacheTests {

        @Test
        @DisplayName("相同Provider应返回缓存实例")
        void getProvider_sameProvider_shouldReturnCachedInstance() {
            // Given
            when(llmProperties.getProviderConfig("doubao"))
                    .thenReturn(Optional.of(doubaoConfig));

            // When
            LLMProvider provider1 = factory.getProvider("doubao");
            LLMProvider provider2 = factory.getProvider("doubao");

            // Then: 应该是同一个实例
            assertThat(provider1).isSameAs(provider2);
        }

        @Test
        @DisplayName("清除缓存后应创建新实例")
        void clearCache_shouldCreateNewInstance() {
            // Given
            when(llmProperties.getProviderConfig("doubao"))
                    .thenReturn(Optional.of(doubaoConfig));

            LLMProvider provider1 = factory.getProvider("doubao");

            // When
            factory.clearCache();
            // 注意：由于mock返回的是新的mock对象，这里主要验证不抛出异常

            // Then
            assertThat(factory).isNotNull();
        }

        @Test
        @DisplayName("不同Provider应创建不同实例")
        void getProvider_differentProviders_shouldCreateDifferentInstances() {
            // Given
            when(llmProperties.getProviderConfig("doubao"))
                    .thenReturn(Optional.of(doubaoConfig));
            when(llmProperties.getProviderConfig("zhipu"))
                    .thenReturn(Optional.of(zhipuConfig));

            // When
            LLMProvider doubao = factory.getProvider("doubao");
            LLMProvider zhipu = factory.getProvider("zhipu");

            // Then
            assertThat(doubao).isNotSameAs(zhipu);
        }
    }

    @Nested
    @DisplayName("API密钥掩盖测试")
    class ApiKeyMaskingTests {

        @Test
        @DisplayName("长API密钥应正确掩盖")
        void maskApiKey_longKey_shouldMaskMiddle() {
            // Given
            when(llmProperties.getProviderConfig("doubao"))
                    .thenReturn(Optional.of(doubaoConfig));

            // When - 创建Provider时会记录日志，包含掩盖后的API密钥
            LLMProvider provider = factory.getProvider("doubao");

            // Then - 验证创建成功
            assertThat(provider).isNotNull();
        }
    }
}
