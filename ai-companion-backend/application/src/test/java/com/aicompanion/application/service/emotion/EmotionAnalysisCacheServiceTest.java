package com.aicompanion.application.service.emotion;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Conversation;
import com.aicompanion.infrastructure.repository.mapper.ConversationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 情绪缓存服务单元测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EmotionAnalysisCacheService 单元测试")
class EmotionAnalysisCacheServiceTest {

    @Mock
    private ConversationMapper conversationMapper;

    private EmotionAnalysisCacheService cacheService;

    @BeforeEach
    void setUp() {
        cacheService = new EmotionAnalysisCacheService(conversationMapper);
    }

    @Nested
    @DisplayName("getCachedEmotion 方法测试")
    class GetCachedEmotionTests {

        @Test
        @DisplayName("有缓存情绪时应返回EmotionAnalysis")
        void getCachedEmotion_withStoredEmotion_shouldReturnAnalysis() {
            // Given
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .latestEmotionType("happy")
                    .latestEmotionScore(new BigDecimal("0.85"))
                    .latestEmotionReason("用户提到升职了")
                    .latestEmotionUpdatedAt(LocalDateTime.now())
                    .build();

            // When
            EmotionAnalysis result = cacheService.getCachedEmotion(conversation);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getEmotionType()).isEqualTo("happy");
            assertThat(result.getEmotionScore()).isEqualTo(0.85);
            assertThat(result.getReason()).isEqualTo("用户提到升职了");
            assertThat(result.getAnalyzerType()).isEqualTo("cached");
        }

        @Test
        @DisplayName("无缓存情绪时应返回null")
        void getCachedEmotion_withoutStoredEmotion_shouldReturnNull() {
            // Given
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .build();

            // When
            EmotionAnalysis result = cacheService.getCachedEmotion(conversation);

            // Then
            assertThat(result).isNull();
        }
    }

    @Nested
    @DisplayName("updateCachedEmotion 方法测试")
    class UpdateCachedEmotionTests {

        @Test
        @DisplayName("应正确调用mapper更新情绪缓存")
        void updateCachedEmotion_shouldCallMapperWithCorrectParams() {
            // Given
            Long conversationId = 1L;
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("sad")
                    .emotionScore(0.6)
                    .reason("用户提到分手了")
                    .confidence(0.85)
                    .build();

            // When
            cacheService.updateCachedEmotion(conversationId, analysis);

            // Then
            verify(conversationMapper).updateLatestEmotion(
                    eq(conversationId),
                    eq("sad"),
                    eq(new BigDecimal("0.6")),
                    eq("用户提到分手了"),
                    eq(new BigDecimal("0.85"))
            );
        }

        @Test
        @DisplayName("置信度为空时应使用默认值0.7")
        void updateCachedEmotion_nullConfidence_shouldUseDefault() {
            // Given
            Long conversationId = 1L;
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("happy")
                    .emotionScore(0.9)
                    .reason("用户很开心")
                    .confidence(null)
                    .build();

            // When
            cacheService.updateCachedEmotion(conversationId, analysis);

            // Then
            verify(conversationMapper).updateLatestEmotion(
                    eq(conversationId),
                    eq("happy"),
                    eq(new BigDecimal("0.9")),
                    eq("用户很开心"),
                    eq(new BigDecimal("0.7"))
            );
        }

        @Test
        @DisplayName("mapper调用失败时应抛出异常")
        void updateCachedEmotion_mapperFails_shouldPropagateException() {
            // Given
            Long conversationId = 1L;
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("happy")
                    .emotionScore(0.9)
                    .build();

            doThrow(new RuntimeException("DB error"))
                    .when(conversationMapper).updateLatestEmotion(any(), any(), any(), any(), any());

            // When / Then
            org.assertj.core.api.Assertions.assertThatThrownBy(
                    () -> cacheService.updateCachedEmotion(conversationId, analysis))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("DB error");
        }
    }
}
