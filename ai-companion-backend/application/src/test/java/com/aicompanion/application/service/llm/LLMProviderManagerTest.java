package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * LLMProviderManager 单元测试
 *
 * 测试场景：
 * 1. 根据场景获取Provider
 * 2. 故障转移逻辑
 * 3. 失败计数和重置
 * 4. 健康状态检查
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LLM Provider管理器测试")
class LLMProviderManagerTest {

    @Mock
    private LlmProperties llmProperties;

    @Mock
    private LLMProviderFactory providerFactory;

    @Mock
    private LLMProvider doubaoProvider;

    @Mock
    private LLMProvider zhipuProvider;

    @Mock
    private LLMProvider qwenProvider;

    private LLMProviderManager manager;

    @BeforeEach
    void setUp() {
        // 默认配置：主provider是doubao，fallback是zhipu和qwen
        lenient().when(llmProperties.getPrimary()).thenReturn("doubao");
        lenient().when(llmProperties.getFallback()).thenReturn(List.of("zhipu", "qwen"));

        // Provider工厂返回对应的mock
        lenient().when(providerFactory.getProvider("doubao")).thenReturn(doubaoProvider);
        lenient().when(providerFactory.getProvider("zhipu")).thenReturn(zhipuProvider);
        lenient().when(providerFactory.getProvider("qwen")).thenReturn(qwenProvider);

        // Provider名称
        lenient().when(doubaoProvider.getProviderName()).thenReturn("doubao");
        lenient().when(zhipuProvider.getProviderName()).thenReturn("zhipu");
        lenient().when(qwenProvider.getProviderName()).thenReturn("qwen");

        manager = new LLMProviderManager(llmProperties, providerFactory);
    }

    @Nested
    @DisplayName("获取Provider测试")
    class GetProviderTests {

        @Test
        @DisplayName("健康的主Provider应被返回")
        void getProvider_healthyPrimary_shouldReturnPrimary() {
            // When
            LLMProvider result = manager.getProvider(LLMScene.CHAT);

            // Then
            assertThat(result).isEqualTo(doubaoProvider);
        }

        @Test
        @DisplayName("主Provider不健康时应切换到备用")
        void getProvider_unhealthyPrimary_shouldFallback() {
            // Given: 主Provider连续失败达到阈值
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            manager.recordFailure("doubao"); // 达到阈值

            // When
            LLMProvider result = manager.getProvider(LLMScene.CHAT);

            // Then: 应该使用第一个健康的备用Provider
            assertThat(result).isEqualTo(zhipuProvider);
        }

        @Test
        @DisplayName("所有Provider都不健康时应抛出异常")
        void getProvider_allUnhealthy_shouldThrowException() {
            // Given: 所有Provider都不健康
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            manager.recordFailure("zhipu");
            manager.recordFailure("zhipu");
            manager.recordFailure("zhipu");
            manager.recordFailure("qwen");
            manager.recordFailure("qwen");
            manager.recordFailure("qwen");

            // When & Then
            assertThatThrownBy(() -> manager.getProvider(LLMScene.CHAT))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("所有Provider都不可用");
        }
    }

    @Nested
    @DisplayName("主Provider测试")
    class PrimaryProviderTests {

        @Test
        @DisplayName("getPrimaryProvider应返回主Provider")
        void getPrimaryProvider_shouldReturnPrimary() {
            // When
            LLMProvider result = manager.getPrimaryProvider();

            // Then
            assertThat(result).isEqualTo(doubaoProvider);
        }
    }

    @Nested
    @DisplayName("备用Provider测试")
    class BackupProviderTests {

        @Test
        @DisplayName("getBackupProvider应返回第一个备用Provider")
        void getBackupProvider_shouldReturnFirstFallback() {
            // When
            LLMProvider result = manager.getBackupProvider(LLMScene.CHAT);

            // Then
            assertThat(result).isEqualTo(zhipuProvider);
        }

        @Test
        @DisplayName("没有备用Provider时应抛出异常")
        void getBackupProvider_noFallback_shouldThrowException() {
            // Given: 没有配置备用Provider
            when(llmProperties.getFallback()).thenReturn(List.of());
            manager = new LLMProviderManager(llmProperties, providerFactory);

            // When & Then
            assertThatThrownBy(() -> manager.getBackupProvider(LLMScene.CHAT))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("没有配置备用Provider");
        }
    }

    @Nested
    @DisplayName("失败计数测试")
    class FailureCountTests {

        @Test
        @DisplayName("记录失败应增加计数")
        void recordFailure_shouldIncreaseCount() {
            // When
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");

            // Then
            assertThat(manager.getFailureCount("doubao")).isEqualTo(2);
        }

        @Test
        @DisplayName("记录成功应重置计数")
        void recordSuccess_shouldResetCount() {
            // Given
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            assertThat(manager.getFailureCount("doubao")).isEqualTo(2);

            // When
            manager.recordSuccess("doubao");

            // Then
            assertThat(manager.getFailureCount("doubao")).isEqualTo(0);
        }

        @Test
        @DisplayName("手动重置应清除计数")
        void resetFailureCount_shouldClearCount() {
            // Given
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");

            // When
            manager.resetFailureCount("doubao");

            // Then
            assertThat(manager.getFailureCount("doubao")).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("健康状态测试")
    class HealthStatusTests {

        @Test
        @DisplayName("默认状态所有Provider应健康")
        void getProviderHealthStatus_default_shouldAllBeHealthy() {
            // When
            Map<String, Boolean> healthStatus = manager.getProviderHealthStatus();

            // Then
            assertThat(healthStatus).containsEntry("doubao", true);
            assertThat(healthStatus).containsEntry("zhipu", true);
            assertThat(healthStatus).containsEntry("qwen", true);
        }

        @Test
        @DisplayName("失败超过阈值的Provider应不健康")
        void getProviderHealthStatus_exceedThreshold_shouldBeUnhealthy() {
            // Given
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            manager.recordFailure("doubao"); // 达到阈值

            // When
            Map<String, Boolean> healthStatus = manager.getProviderHealthStatus();

            // Then
            assertThat(healthStatus).containsEntry("doubao", false);
            assertThat(healthStatus).containsEntry("zhipu", true);
            assertThat(healthStatus).containsEntry("qwen", true);
        }
    }

    @Nested
    @DisplayName("故障转移恢复测试")
    class FailureRecoveryTests {

        @Test
        @DisplayName("Provider恢复后应重新变为健康")
        void providerRecovery_shouldBecomeHealthyAgain() {
            // Given: Provider达到失败阈值
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            manager.recordFailure("doubao");
            assertThat(manager.getFailureCount("doubao")).isEqualTo(3);

            // When: 记录成功
            manager.recordSuccess("doubao");

            // Then: 应该重新健康
            assertThat(manager.getFailureCount("doubao")).isEqualTo(0);
            Map<String, Boolean> healthStatus = manager.getProviderHealthStatus();
            assertThat(healthStatus).containsEntry("doubao", true);
        }
    }
}
