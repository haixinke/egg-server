package com.aicompanion.application.service.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * EmbeddingServiceImpl 单元测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Embedding服务测试")
class EmbeddingServiceImplTest {

    @Mock
    private EmbeddingProviderManager providerManager;

    @Mock
    private EmbeddingProvider mockProvider;

    private EmbeddingServiceImpl embeddingService;

    @BeforeEach
    void setUp() {
        lenient().when(providerManager.getPrimaryProvider()).thenReturn(mockProvider);
        embeddingService = new EmbeddingServiceImpl(providerManager);
    }

    @Nested
    @DisplayName("单文本Embedding测试")
    class SingleEmbedTests {

        @Test
        @DisplayName("正常文本应返回embedding向量")
        void embed_validText_shouldReturnEmbedding() {
            // Given
            String text = "这是一个测试文本";
            float[] expectedEmbedding = new float[]{0.1f, 0.2f, 0.3f, 0.4f, 0.5f};
            when(mockProvider.embed(text)).thenReturn(expectedEmbedding);

            // When
            float[] result = embeddingService.embed(text);

            // Then
            assertThat(result).isEqualTo(expectedEmbedding);
            verify(mockProvider).embed(text);
        }

        @Test
        @DisplayName("空文本应抛出异常")
        void embed_nullText_shouldThrowException() {
            // When & Then
            assertThatThrownBy(() -> embeddingService.embed(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("输入文本不能为空");
        }

        @Test
        @DisplayName("空白文本应抛出异常")
        void embed_blankText_shouldThrowException() {
            // When & Then
            assertThatThrownBy(() -> embeddingService.embed("   "))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("输入文本不能为空");
        }

        @Test
        @DisplayName("Provider异常应包装为EmbeddingException")
        void embed_providerException_shouldWrapException() {
            // Given
            String text = "测试文本";
            when(mockProvider.embed(text)).thenThrow(new RuntimeException("API调用失败"));

            // When & Then
            assertThatThrownBy(() -> embeddingService.embed(text))
                    .isInstanceOf(EmbeddingException.class)
                    .hasMessageContaining("Embedding生成失败");
        }
    }

    @Nested
    @DisplayName("批量Embedding测试")
    class BatchEmbedTests {

        @Test
        @DisplayName("正常文本列表应返回embedding矩阵")
        void embedBatch_validTexts_shouldReturnEmbeddings() {
            // Given
            String[] texts = new String[]{"文本1", "文本2", "文本3"};
            List<float[]> expectedResults = List.of(
                    new float[]{0.1f, 0.2f},
                    new float[]{0.3f, 0.4f},
                    new float[]{0.5f, 0.6f}
            );
            when(mockProvider.embedBatch(List.of(texts))).thenReturn(expectedResults);

            // When
            float[][] result = embeddingService.embedBatch(texts);

            // Then
            assertThat(result).hasDimensions(3, 2);
            assertThat(result[0]).containsExactly(0.1f, 0.2f);
            assertThat(result[1]).containsExactly(0.3f, 0.4f);
            assertThat(result[2]).containsExactly(0.5f, 0.6f);
        }

        @Test
        @DisplayName("空数组应抛出异常")
        void embedBatch_nullArray_shouldThrowException() {
            // When & Then
            assertThatThrownBy(() -> embeddingService.embedBatch(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("文本列表不能为空");
        }

        @Test
        @DisplayName("空文本数组应抛出异常")
        void embedBatch_emptyArray_shouldThrowException() {
            // When & Then
            assertThatThrownBy(() -> embeddingService.embedBatch(new String[]{}))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("文本列表不能为空");
        }

        @Test
        @DisplayName("批量Provider异常应包装为EmbeddingException")
        void embedBatch_providerException_shouldWrapException() {
            // Given
            String[] texts = new String[]{"文本1", "文本2"};
            when(mockProvider.embedBatch(any())).thenThrow(new RuntimeException("批量API调用失败"));

            // When & Then
            assertThatThrownBy(() -> embeddingService.embedBatch(texts))
                    .isInstanceOf(EmbeddingException.class)
                    .hasMessageContaining("批量Embedding生成失败");
        }
    }

    @Nested
    @DisplayName("向量维度测试")
    class DimensionTests {

        @Test
        @DisplayName("应返回Provider的维度")
        void getDimension_providerAvailable_shouldReturnDimension() {
            // Given
            when(mockProvider.getDimension()).thenReturn(1024);

            // When
            int dimension = embeddingService.getDimension();

            // Then
            assertThat(dimension).isEqualTo(1024);
        }

        @Test
        @DisplayName("Provider异常时应返回默认维度1024")
        void getDimension_providerException_shouldReturnDefault() {
            // Given
            when(providerManager.getPrimaryProvider()).thenThrow(new RuntimeException("Provider不可用"));

            // When
            int dimension = embeddingService.getDimension();

            // Then
            assertThat(dimension).isEqualTo(1024);
        }
    }

    @Nested
    @DisplayName("可用性检查测试")
    class AvailabilityTests {

        @Test
        @DisplayName("Provider可用时应返回true")
        void isAvailable_providerAvailable_shouldReturnTrue() {
            // When
            boolean available = embeddingService.isAvailable();

            // Then
            assertThat(available).isTrue();
        }

        @Test
        @DisplayName("Provider不可用时应返回false")
        void isAvailable_providerNotAvailable_shouldReturnFalse() {
            // Given
            when(providerManager.getPrimaryProvider()).thenThrow(new RuntimeException("Provider不可用"));

            // When
            boolean available = embeddingService.isAvailable();

            // Then
            assertThat(available).isFalse();
        }
    }
}
