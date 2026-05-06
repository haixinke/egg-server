package com.aicompanion.application.service.emotion;

import com.aicompanion.application.service.impl.emotion.KeywordEmotionAnalyzer;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("关键词情绪分析器测试")
class KeywordEmotionAnalyzerTest {

    private KeywordEmotionAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new KeywordEmotionAnalyzer();
    }

    @Nested
    @DisplayName("基础情绪识别")
    class BasicRecognitionTests {

        @Test
        @DisplayName("开心关键词 - 识别为happy")
        void analyze_happyKeywords_returnsHappy() {
            EmotionAnalysis result = analyzer.analyze("今天太开心了！", List.of());

            assertThat(result.getEmotionType()).isEqualTo("happy");
            assertThat(result.getEmotionScore()).isGreaterThan(0.5);
            assertThat(result.getAnalyzerType()).isEqualTo("keyword");
        }

        @Test
        @DisplayName("难过关键词 - 识别为sad")
        void analyze_sadKeywords_returnsSad() {
            EmotionAnalysis result = analyzer.analyze("我感到非常难过和伤心", List.of());

            assertThat(result.getEmotionType()).isEqualTo("sad");
            assertThat(result.getEmotionScore()).isGreaterThan(0.5);
        }

        @Test
        @DisplayName("生气关键词 - 识别为angry")
        void analyze_angryKeywords_returnsAngry() {
            EmotionAnalysis result = analyzer.analyze("气死我了，好烦！", List.of());

            assertThat(result.getEmotionType()).isEqualTo("angry");
            assertThat(result.getEmotionScore()).isGreaterThan(0.5);
        }

        @Test
        @DisplayName("无关键词 - 识别为neutral")
        void analyze_noKeywords_returnsNeutral() {
            EmotionAnalysis result = analyzer.analyze("今天天气不错", List.of());

            assertThat(result.getEmotionType()).isEqualTo("neutral");
        }
    }

    @Nested
    @DisplayName("边界情况")
    class EdgeCaseTests {

        @Test
        @DisplayName("空消息 - 返回neutral")
        void analyze_emptyMessage_returnsNeutral() {
            EmotionAnalysis result = analyzer.analyze("", List.of());

            assertThat(result.getEmotionType()).isEqualTo("neutral");
            assertThat(result.getEmotionScore()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("null消息 - 返回neutral")
        void analyze_nullMessage_returnsNeutral() {
            EmotionAnalysis result = analyzer.analyze(null, List.of());

            assertThat(result.getEmotionType()).isEqualTo("neutral");
            assertThat(result.getEmotionScore()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("情绪分数不超过1.0")
        void analyze_multipleKeywords_scoreNotExceed1() {
            EmotionAnalysis result = analyzer.analyze("开心快乐喜欢爱棒好幸福感谢谢谢", List.of());

            assertThat(result.getEmotionScore()).isLessThanOrEqualTo(1.0);
        }

        @Test
        @DisplayName("混合关键词 - 取最多的")
        void analyze_mixedKeywords_takesDominant() {
            // happy: 开心, 快乐 = 2; sad: 难过 = 1
            EmotionAnalysis result = analyzer.analyze("虽然有点难过，但还是很开心快乐", List.of());

            assertThat(result.getEmotionType()).isEqualTo("happy");
        }

        @Test
        @DisplayName("历史消息被忽略 - 关键词分析不使用上下文")
        void analyze_withHistory_ignoresHistory() {
            List<com.aicompanion.domain.entity.Message> history = List.of(); // 不会被使用
            EmotionAnalysis result1 = analyzer.analyze("今天很开心", history);
            EmotionAnalysis result2 = analyzer.analyze("今天很开心", null);

            assertThat(result1.getEmotionType()).isEqualTo(result2.getEmotionType());
        }

        @Test
        @DisplayName("返回的置信度为固定值0.6")
        void analyze_alwaysReturnsConfidence0_6() {
            EmotionAnalysis result = analyzer.analyze("开心", List.of());

            assertThat(result.getConfidence()).isEqualTo(0.6);
        }
    }
}
