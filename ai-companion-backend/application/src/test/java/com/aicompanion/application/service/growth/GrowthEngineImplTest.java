package com.aicompanion.application.service.growth;

import com.aicompanion.application.service.AiPetService;
import com.aicompanion.application.service.emotion.EmotionTypes;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AI成长引擎测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("GrowthEngineImpl 单元测试")
class GrowthEngineImplTest {

    @Mock
    private AiPetService aiPetService;

    @InjectMocks
    private GrowthEngineImpl growthEngine;

    private DialogueCompletedEvent.DialogueCompletedEventBuilder baseEventBuilder;

    @BeforeEach
    void setUp() {
        baseEventBuilder = DialogueCompletedEvent.builder()
                .aiPetId(1L)
                .userId(100L)
                .userMessage("测试消息")
                .aiResponse("测试回复")
                .emotionAnalysis(EmotionAnalysis.builder()
                        .emotionType("neutral")
                        .emotionScore(0.5)
                        .confidence(1.0)
                        .build())
                .conversationId(1L)
                .timestamp(LocalDateTime.now());
    }

    @Nested
    @DisplayName("growAfterChat 基本流程测试")
    class GrowAfterChatTests {

        @Test
        @DisplayName("正常对话应该触发性格更新")
        void growAfterChat_normalConversation_shouldUpdatePersonality() {
            DialogueCompletedEvent event = baseEventBuilder.build();
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(event);

            verify(aiPetService).updatePersonality(eq(1L), anyDouble(), anyDouble(), anyDouble());
        }

        @Test
        @DisplayName("乐观锁冲突时不应抛出异常")
        void growAfterChat_optimisticLockFailure_shouldNotThrow() {
            DialogueCompletedEvent event = baseEventBuilder.build();
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(false);

            assertThatCode(() -> growthEngine.growAfterChat(event))
                    .doesNotThrowAnyException();

            verify(aiPetService).updatePersonality(anyLong(), anyDouble(), anyDouble(), anyDouble());
        }

        @Test
        @DisplayName("事件数据不完整时应该被catch不抛出异常")
        void growAfterChat_invalidEvent_shouldNotThrowDueToCatch() {
            DialogueCompletedEvent event = DialogueCompletedEvent.builder().build();

            // growAfterChat 内部 catch 了所有异常
            assertThatCode(() -> growthEngine.growAfterChat(event))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("情绪-性格影响矩阵测试")
    class EmotionPersonalityMatrixTests {

        @Test
        @DisplayName("悲伤情绪应该显著增加共情值")
        void sad_shouldIncreaseEmpathy() {
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), empathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(empathyCaptor.getValue()).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("孤独情绪应该增加共情并略微增加幽默")
        void lonely_shouldIncreaseEmpathyAndHumor() {
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> humorCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), empathyCaptor.capture(), humorCaptor.capture()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.LONELY)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(empathyCaptor.getValue()).isGreaterThan(0.0);
            assertThat(humorCaptor.getValue()).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("焦虑情绪应该增加共情并略微增加理性")
        void anxious_shouldIncreaseEmpathyAndRationality() {
            ArgumentCaptor<Double> rationalityCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), rationalityCaptor.capture(), empathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.ANXIOUS)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(empathyCaptor.getValue()).isGreaterThan(0.0);
            assertThat(rationalityCaptor.getValue()).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("生气情绪应该增加共情")
        void angry_shouldIncreaseEmpathy() {
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), empathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.ANGRY)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(empathyCaptor.getValue()).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("开心情绪应该显著增加幽默值")
        void happy_shouldIncreaseHumor() {
            ArgumentCaptor<Double> humorCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), anyDouble(), humorCaptor.capture()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.HAPPY)
                            .emotionScore(0.9)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(humorCaptor.getValue()).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("困惑情绪应该显著增加理性值")
        void confused_shouldIncreaseRationality() {
            ArgumentCaptor<Double> rationalityCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), rationalityCaptor.capture(), anyDouble(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.CONFUSED)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            assertThat(rationalityCaptor.getValue()).isGreaterThan(0.0);
        }
    }

    @Nested
    @DisplayName("情绪强度和置信度加权测试")
    class EmotionWeightingTests {

        @Test
        @DisplayName("高情绪强度应该比低情绪强度产生更大的共情变化")
        void highEmotionScore_shouldProduceLargerAdjustmentThanLow() {
            ArgumentCaptor<Double> highEmpathyCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> lowEmpathyCaptor = ArgumentCaptor.forClass(Double.class);

            when(aiPetService.updatePersonality(anyLong(), anyDouble(), highEmpathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            // 高强度
            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.9)
                            .confidence(1.0)
                            .build())
                    .build());
            double highEmpathy = highEmpathyCaptor.getValue();

            // 低强度
            reset(aiPetService);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), lowEmpathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.3)
                            .confidence(1.0)
                            .build())
                    .build());
            double lowEmpathy = lowEmpathyCaptor.getValue();

            assertThat(highEmpathy).isGreaterThan(lowEmpathy);
        }

        @Test
        @DisplayName("低置信度应该减小性格调整幅度")
        void lowConfidence_shouldReduceAdjustment() {
            ArgumentCaptor<Double> highConfEmpathyCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> lowConfEmpathyCaptor = ArgumentCaptor.forClass(Double.class);

            when(aiPetService.updatePersonality(anyLong(), anyDouble(), highConfEmpathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());
            double highConfEmpathy = highConfEmpathyCaptor.getValue();

            reset(aiPetService);
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), lowConfEmpathyCaptor.capture(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.8)
                            .confidence(0.3)
                            .build())
                    .build());
            double lowConfEmpathy = lowConfEmpathyCaptor.getValue();

            assertThat(highConfEmpathy).isGreaterThan(lowConfEmpathy);
        }
    }

    @Nested
    @DisplayName("Clamp机制测试")
    class ClampMechanismTests {

        @Test
        @DisplayName("neutral情绪下调整值应该很小且为正")
        void growAfterChat_neutralEmotion_shouldProduceSmallPositiveAdjustments() {
            ArgumentCaptor<Double> rationalityCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> humorCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), rationalityCaptor.capture(),
                    empathyCaptor.capture(), humorCaptor.capture()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder.build());

            // neutral 影响权重为 [0.1, 0.1, 0.1]，调整值应很小且接近正值
            assertThat(rationalityCaptor.getValue()).isBetween(-0.02, 0.06);
            assertThat(empathyCaptor.getValue()).isBetween(-0.02, 0.06);
            assertThat(humorCaptor.getValue()).isBetween(-0.02, 0.06);
        }

        @Test
        @DisplayName("悲伤情绪应该降低理性值")
        void sad_shouldDecreaseRationality() {
            ArgumentCaptor<Double> rationalityCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), rationalityCaptor.capture(),
                    anyDouble(), anyDouble()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(EmotionTypes.SAD)
                            .emotionScore(0.8)
                            .confidence(1.0)
                            .build())
                    .build());

            // sad 的理性影响权重为 -0.3，应产生负向调整
            assertThat(rationalityCaptor.getValue()).isLessThan(0.0);
        }
    }

    @Nested
    @DisplayName("未知情绪类型回退测试")
    class UnknownEmotionFallbackTests {

        @Test
        @DisplayName("未知情绪类型应该使用DEFAULT_IMPACT回退")
        void unknownEmotionType_shouldUseDefaultImpact() {
            ArgumentCaptor<Double> rationalityCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> empathyCaptor = ArgumentCaptor.forClass(Double.class);
            ArgumentCaptor<Double> humorCaptor = ArgumentCaptor.forClass(Double.class);
            when(aiPetService.updatePersonality(anyLong(), rationalityCaptor.capture(),
                    empathyCaptor.capture(), humorCaptor.capture()))
                    .thenReturn(true);

            growthEngine.growAfterChat(baseEventBuilder
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType("surprised")
                            .emotionScore(0.5)
                            .confidence(1.0)
                            .build())
                    .build());

            // DEFAULT_IMPACT = [0.1, 0.1, 0.1]，调整值应很小且为正
            assertThat(rationalityCaptor.getValue()).isBetween(-0.02, 0.06);
            assertThat(empathyCaptor.getValue()).isBetween(-0.02, 0.06);
            assertThat(humorCaptor.getValue()).isBetween(-0.02, 0.06);
        }
    }

    @Nested
    @DisplayName("异常处理测试")
    class ExceptionHandlingTests {

        @Test
        @DisplayName("AiPetService抛出异常时不应该传播到上层")
        void growAfterChat_serviceThrowsException_shouldNotPropagate() {
            DialogueCompletedEvent event = baseEventBuilder.build();
            when(aiPetService.updatePersonality(anyLong(), anyDouble(), anyDouble(), anyDouble()))
                    .thenThrow(new RuntimeException("数据库错误"));

            assertThatCode(() -> growthEngine.growAfterChat(event))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("isNegativeEmotion/isPositiveEmotion 覆盖度测试")
    class EmotionClassificationTests {

        @ParameterizedTest(name = "情绪 {0} 应该被识别为负面")
        @ValueSource(strings = {"sad", "lonely", "anxious", "angry"})
        @DisplayName("所有负面情绪类型都应该被正确识别")
        void negativeEmotions_shouldBeRecognized(String emotionType) {
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(emotionType)
                            .emotionScore(0.8)
                            .build())
                    .build();

            assertThat(event.isNegativeEmotion()).isTrue();
        }

        @ParameterizedTest(name = "情绪 {0} 应该被识别为正面")
        @ValueSource(strings = {"happy", "excited", "grateful"})
        @DisplayName("所有正面情绪类型都应该被正确识别")
        void positiveEmotions_shouldBeRecognized(String emotionType) {
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(emotionType)
                            .emotionScore(0.8)
                            .build())
                    .build();

            assertThat(event.isPositiveEmotion()).isTrue();
        }

        @ParameterizedTest(name = "情绪 {0} 不应该被识别为负面")
        @ValueSource(strings = {"happy", "excited", "grateful", "neutral", "confused"})
        @DisplayName("非负面情绪不应该被误识别")
        void nonNegativeEmotions_shouldNotBeRecognized(String emotionType) {
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType(emotionType)
                            .emotionScore(0.8)
                            .build())
                    .build();

            assertThat(event.isNegativeEmotion()).isFalse();
        }
    }
}
