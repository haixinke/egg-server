package com.aicompanion.application.service.emotion;

import com.aicompanion.application.config.EmotionAnalysisProperties;
import com.aicompanion.application.service.impl.emotion.HybridEmotionAnalyzer;
import com.aicompanion.application.service.impl.emotion.KeywordEmotionAnalyzer;
import com.aicompanion.application.service.impl.emotion.LLMEmotionAnalyzer;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("混合情绪分析器测试")
class HybridEmotionAnalyzerTest {

    @Mock
    private LLMEmotionAnalyzer llmAnalyzer;

    private KeywordEmotionAnalyzer keywordAnalyzer;
    private HybridEmotionAnalyzer hybridAnalyzer;

    @BeforeEach
    void setUp() {
        keywordAnalyzer = new KeywordEmotionAnalyzer();
        EmotionAnalysisProperties properties = new EmotionAnalysisProperties();
        hybridAnalyzer = new HybridEmotionAnalyzer(llmAnalyzer, keywordAnalyzer, properties);
    }

    @Nested
    @DisplayName("LLM正常时使用LLM结果")
    class LlmSuccessTests {

        @Test
        @DisplayName("LLM返回高置信度结果 - 直接使用")
        void analyze_llmHighConfidence_usesLlmResult() {
            EmotionAnalysis llmResult = EmotionAnalysis.builder()
                    .emotionType("sad")
                    .emotionScore(0.8)
                    .confidence(0.9)
                    .analyzerType("llm")
                    .build();

            when(llmAnalyzer.analyze(anyString(), any())).thenReturn(llmResult);

            EmotionAnalysis result = hybridAnalyzer.analyze("我很难过", List.of());

            assertThat(result.getEmotionType()).isEqualTo("sad");
            assertThat(result.getAnalyzerType()).isEqualTo("llm");
        }
    }

    @Nested
    @DisplayName("降级到关键词")
    class FallbackTests {

        @Test
        @DisplayName("LLM抛异常 - 降级到关键词")
        void analyze_llmThrows_fallsBackToKeyword() {
            when(llmAnalyzer.analyze(anyString(), any()))
                    .thenThrow(new RuntimeException("timeout"));

            EmotionAnalysis result = hybridAnalyzer.analyze("今天好开心啊", List.of());

            assertThat(result.getEmotionType()).isEqualTo("happy");
            assertThat(result.getAnalyzerType()).isEqualTo("keyword");
        }

        @Test
        @DisplayName("LLM返回低置信度 - 降级到关键词")
        void analyze_llmLowConfidence_fallsBackToKeyword() {
            EmotionAnalysis lowConfidence = EmotionAnalysis.builder()
                    .emotionType("neutral")
                    .emotionScore(0.3)
                    .confidence(0.2) // 低于0.3阈值
                    .analyzerType("llm")
                    .build();

            when(llmAnalyzer.analyze(anyString(), any())).thenReturn(lowConfidence);

            EmotionAnalysis result = hybridAnalyzer.analyze("我非常难过和伤心", List.of());

            // 关键词分析器会识别为sad
            assertThat(result.getAnalyzerType()).isEqualTo("keyword");
        }
    }

    @Nested
    @DisplayName("配置验证")
    class ConfigTests {

        @Test
        @DisplayName("getType返回hybrid")
        void getType_returnsHybrid() {
            assertThat(hybridAnalyzer.getType()).isEqualTo("hybrid");
        }
    }
}
