package com.aicompanion.application.service.emotion;

import com.aicompanion.application.service.MessageService;
import com.aicompanion.application.service.impl.emotion.EmotionAdapterImpl;
import com.aicompanion.domain.dto.response.EmotionAdjustmentResult;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * EmotionAdapter单元测试
 *
 * 测试情绪适配服务的各种场景
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("情绪适配服务测试")
class EmotionAdapterTest {

    @Mock
    private MessageService messageService;

    private EmotionAdapter emotionAdapter;

    @BeforeEach
    void setUp() {
        emotionAdapter = new EmotionAdapterImpl(messageService);
    }

    @Nested
    @DisplayName("难过情绪适配测试")
    class SadEmotionTests {

        @Test
        @DisplayName("难过情绪 - 应该提升共情度，降低理性度")
        void adjustAIResponseStyle_whenSad_shouldIncreaseEmpathyDecreaseRationality() {
            // Given
            String userMessage = "我今天好难过啊，感觉什么都不顺";
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            EmotionAnalysis emotionAnalysis = EmotionAnalysis.builder()
                    .emotionType("sad")
                    .emotionScore(0.8)
                    .build();

            when(messageService.analyzeEmotion(anyString())).thenReturn(emotionAnalysis);

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyle(
                    userMessage, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            assertThat(result.getUserEmotionType()).isEqualTo("sad");
            assertThat(result.getUserEmotionScore()).isEqualTo(0.8);

            // 难过时：共情度应该提升，理性度应该降低
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(currentEmpathy);
            assertThat(result.getAdjustedRationality()).isLessThan(currentRationality);

            // 参数应该在0-1范围内
            assertThat(result.getAdjustedRationality()).isBetween(0.0, 1.0);
            assertThat(result.getAdjustedEmpathy()).isBetween(0.0, 1.0);
            assertThat(result.getAdjustedHumor()).isBetween(0.0, 1.0);

            assertThat(result.getAdjustmentReason()).contains("难过").contains("共情");
        }

        @Test
        @DisplayName("非常难过（高情绪分数）- 应该大幅提升共情度")
        void adjustAIResponseStyle_whenVerySad_shouldSignificantlyIncreaseEmpathy() {
            // Given
            Double currentRationality = 0.6;
            Double currentEmpathy = 0.4;
            Double currentHumor = 0.5;

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "sad", 0.95, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            // 计算公式：0.4 + (0.3 * 0.95) = 0.685
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.65); // 大幅提升
            assertThat(result.getAdjustedRationality()).isLessThan(0.5); // 大幅降低
        }
    }

    @Nested
    @DisplayName("开心情绪适配测试")
    class HappyEmotionTests {

        @Test
        @DisplayName("开心情绪 - 应该适度提升幽默度")
        void adjustAIResponseStyle_whenHappy_shouldIncreaseHumor() {
            // Given
            String userMessage = "今天太开心了！考试得了满分！";
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.4;

            EmotionAnalysis emotionAnalysis = EmotionAnalysis.builder()
                    .emotionType("happy")
                    .emotionScore(0.9)
                    .build();

            when(messageService.analyzeEmotion(anyString())).thenReturn(emotionAnalysis);

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyle(
                    userMessage, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            assertThat(result.getUserEmotionType()).isEqualTo("happy");
            assertThat(result.getAdjustedHumor()).isGreaterThan(currentHumor);
            assertThat(result.getAdjustmentReason()).contains("开心");
        }

        @Test
        @DisplayName("开心情绪 - 共情度也应该适度提升")
        void adjustAIResponseStyle_whenHappy_shouldAlsoIncreaseEmpathy() {
            // Given
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "happy", 0.8, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.5); // 分享快乐
            assertThat(result.getAdjustedHumor()).isGreaterThan(0.5); // 轻松幽默
        }
    }

    @Nested
    @DisplayName("生气情绪适配测试")
    class AngryEmotionTests {

        @Test
        @DisplayName("生气情绪 - 应该提升理性度，降低幽默度")
        void adjustAIResponseStyle_whenAngry_shouldIncreaseRationalityDecreaseHumor() {
            // Given
            String userMessage = "气死我了！这件事太过分了！";
            Double currentRationality = 0.4;
            Double currentEmpathy = 0.6;
            Double currentHumor = 0.7;

            EmotionAnalysis emotionAnalysis = EmotionAnalysis.builder()
                    .emotionType("angry")
                    .emotionScore(0.85)
                    .build();

            when(messageService.analyzeEmotion(anyString())).thenReturn(emotionAnalysis);

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyle(
                    userMessage, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            assertThat(result.getUserEmotionType()).isEqualTo("angry");

            // 生气时：理性度应该提升（帮助用户冷静），幽默度应该降低
            assertThat(result.getAdjustedRationality()).isGreaterThan(currentRationality);
            assertThat(result.getAdjustedHumor()).isLessThan(currentHumor);

            // 共情度保持高水平（理解用户的愤怒）
            assertThat(result.getAdjustedEmpathy()).isGreaterThanOrEqualTo(0.6);

            assertThat(result.getAdjustmentReason()).contains("生气").contains("理性");
        }
    }

    @Nested
    @DisplayName("平静情绪适配测试")
    class NeutralEmotionTests {

        @Test
        @DisplayName("平静情绪 - 应该保持原有性格参数")
        void adjustAIResponseStyle_whenNeutral_shouldKeepOriginalPersonality() {
            // Given
            String userMessage = "今天天气不错";
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            EmotionAnalysis emotionAnalysis = EmotionAnalysis.builder()
                    .emotionType("neutral")
                    .emotionScore(0.3)
                    .build();

            when(messageService.analyzeEmotion(anyString())).thenReturn(emotionAnalysis);

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyle(
                    userMessage, currentRationality, currentEmpathy, currentHumor
            );

            // Then
            assertThat(result.getUserEmotionType()).isEqualTo("neutral");

            // 平静情绪时：参数应该基本保持不变
            assertThat(result.getAdjustedRationality()).isCloseTo(currentRationality, within(0.1));
            assertThat(result.getAdjustedEmpathy()).isCloseTo(currentEmpathy, within(0.1));
            assertThat(result.getAdjustedHumor()).isCloseTo(currentHumor, within(0.1));
        }
    }

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("调整后参数不应超出0-1范围 - Clamp机制")
        void adjustAIResponseStyle_shouldClampValuesBetween0And1() {
            // Given: 极端的初始值
            Double currentRationality = 0.95; // 已经很高
            Double currentEmpathy = 0.05;     // 已经很低
            Double currentHumor = 0.98;       // 已经很高

            // When: 难过情绪（会提升共情度，降低理性度）
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "sad", 0.9, currentRationality, currentEmpathy, currentHumor
            );

            // Then: 所有参数应该在0-1范围内
            assertThat(result.getAdjustedRationality()).isBetween(0.0, 1.0);
            assertThat(result.getAdjustedEmpathy()).isBetween(0.0, 1.0);
            assertThat(result.getAdjustedHumor()).isBetween(0.0, 1.0);
        }

        @Test
        @DisplayName("低情绪分数 - 调整幅度应该较小")
        void adjustAIResponseStyle_whenLowEmotionScore_shouldHaveSmallAdjustment() {
            // Given
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            // When: 轻微难过
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "sad", 0.4, currentRationality, currentEmpathy, currentHumor
            );

            // Then: 调整幅度应该较小
            assertThat(result.getAdjustedEmpathy() - currentEmpathy).isLessThan(0.2);
            assertThat(currentRationality - result.getAdjustedRationality()).isLessThan(0.2);
        }

        @Test
        @DisplayName("高情绪分数 - 调整幅度应该较大")
        void adjustAIResponseStyle_whenHighEmotionScore_shouldHaveLargeAdjustment() {
            // Given
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            // When: 强烈难过
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "sad", 0.95, currentRationality, currentEmpathy, currentHumor
            );

            // Then: 调整幅度应该较大
            assertThat(result.getAdjustedEmpathy() - currentEmpathy).isGreaterThan(0.2);
        }

        @Test
        @DisplayName("未知情绪类型 - 应该保持原有参数")
        void adjustAIResponseStyle_whenUnknownEmotion_shouldKeepOriginal() {
            // Given
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            // When: 未知情绪
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "unknown", 0.5, currentRationality, currentEmpathy, currentHumor
            );

            // Then: 应该保持原有参数
            assertThat(result.getAdjustedRationality()).isEqualTo(currentRationality);
            assertThat(result.getAdjustedEmpathy()).isEqualTo(currentEmpathy);
            assertThat(result.getAdjustedHumor()).isEqualTo(currentHumor);
        }
    }

    @Nested
    @DisplayName("adjustByAnalysis方法测试")
    class AdjustByAnalysisTests {

        @Test
        @DisplayName("直接传入EmotionAnalysis - 不需要调用messageService")
        void adjustByAnalysis_usesProvidedAnalysisWithoutMessageServiceCall() {
            // Given
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("sad")
                    .emotionScore(0.8)
                    .confidence(0.9)
                    .reason("LLM分析结果")
                    .analyzerType("llm")
                    .build();
            Double currentRationality = 0.5;
            Double currentEmpathy = 0.5;
            Double currentHumor = 0.5;

            // When
            EmotionAdjustmentResult result = emotionAdapter.adjustByAnalysis(
                    analysis, currentRationality, currentEmpathy, currentHumor
            );

            // Then: 不应该调用messageService（verify 0次）
            verify(messageService, never()).analyzeEmotion(anyString());

            assertThat(result.getUserEmotionType()).isEqualTo("sad");
            assertThat(result.getUserEmotionScore()).isEqualTo(0.8);
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(currentEmpathy);
            assertThat(result.getAdjustedRationality()).isLessThan(currentRationality);
        }

        @Test
        @DisplayName("传入happy类型的EmotionAnalysis - 正确适配")
        void adjustByAnalysis_happyAnalysis_correctAdaptation() {
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("happy")
                    .emotionScore(0.9)
                    .build();

            EmotionAdjustmentResult result = emotionAdapter.adjustByAnalysis(
                    analysis, 0.5, 0.5, 0.5
            );

            assertThat(result.getAdjustedHumor()).isGreaterThan(0.5);
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.5);
        }
    }

    @Nested
    @DisplayName("子类型情绪映射测试")
    class SubtypeMappingTests {

        @Test
        @DisplayName("lonely - 映射到sad的调整策略")
        void adjustAIResponseStyleByEmotion_lonely_mapsToSadStrategy() {
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "lonely", 0.7, 0.5, 0.5, 0.5
            );

            assertThat(result.getUserEmotionType()).isEqualTo("lonely");
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.5); // 共情提升
            assertThat(result.getAdjustedRationality()).isLessThan(0.5); // 理性降低
            assertThat(result.getAdjustmentReason()).contains("孤独");
        }

        @Test
        @DisplayName("anxious - 映射到sad的调整策略")
        void adjustAIResponseStyleByEmotion_anxious_mapsToSadStrategy() {
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "anxious", 0.6, 0.5, 0.5, 0.5
            );

            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.5);
            assertThat(result.getAdjustmentReason()).contains("焦虑");
        }

        @Test
        @DisplayName("excited - 映射到happy的调整策略")
        void adjustAIResponseStyleByEmotion_excited_mapsToHappyStrategy() {
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "excited", 0.8, 0.5, 0.5, 0.5
            );

            assertThat(result.getAdjustedHumor()).isGreaterThan(0.5);
            assertThat(result.getAdjustedEmpathy()).isGreaterThan(0.5);
            assertThat(result.getAdjustmentReason()).contains("兴奋");
        }

        @Test
        @DisplayName("grateful - 映射到happy的调整策略")
        void adjustAIResponseStyleByEmotion_grateful_mapsToHappyStrategy() {
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "grateful", 0.7, 0.5, 0.5, 0.5
            );

            assertThat(result.getAdjustedHumor()).isGreaterThan(0.5);
            assertThat(result.getAdjustmentReason()).contains("感恩");
        }

        @Test
        @DisplayName("confused - 独立的调整策略")
        void adjustAIResponseStyleByEmotion_confused_hasOwnStrategy() {
            EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                    "confused", 0.7, 0.5, 0.5, 0.5
            );

            // 困惑：理性提升，共情微升
            assertThat(result.getAdjustedRationality()).isGreaterThan(0.5);
            assertThat(result.getAdjustmentReason()).contains("困惑");
        }

        @Test
        @DisplayName("子类型映射后参数仍在0-1范围内")
        void adjustAIResponseStyleByEmotion_subtypes_clampedToRange() {
            for (String subtype : List.of("lonely", "anxious", "excited", "grateful", "confused")) {
                EmotionAdjustmentResult result = emotionAdapter.adjustAIResponseStyleByEmotion(
                        subtype, 0.95, 0.5, 0.5, 0.5
                );

                assertThat(result.getAdjustedRationality()).isBetween(0.0, 1.0);
                assertThat(result.getAdjustedEmpathy()).isBetween(0.0, 1.0);
                assertThat(result.getAdjustedHumor()).isBetween(0.0, 1.0);
            }
        }
    }

    private org.assertj.core.data.Offset<Double> within(double delta) {
        return org.assertj.core.data.Offset.offset(delta);
    }
}
