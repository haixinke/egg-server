package com.aicompanion.application.config;

import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.application.service.impl.emotion.HybridEmotionAnalyzer;
import com.aicompanion.application.service.impl.emotion.KeywordEmotionAnalyzer;
import com.aicompanion.application.service.impl.emotion.LLMEmotionAnalyzer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * 情绪分析器配置
 *
 * 根据配置文件选择情绪分析策略：keyword / llm / hybrid
 *
 * @author AI Companion Team
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class EmotionAnalyzerConfig {

    private final EmotionAnalysisProperties properties;

    @Bean
    @Primary
    public EmotionAnalyzer emotionAnalyzer(
            LLMEmotionAnalyzer llmEmotionAnalyzer,
            KeywordEmotionAnalyzer keywordEmotionAnalyzer,
            HybridEmotionAnalyzer hybridEmotionAnalyzer) {

        String type = properties.getAnalyzerType();
        log.info("初始化情绪分析器: type={}", type);

        return switch (type.toLowerCase()) {
            case "llm" -> llmEmotionAnalyzer;
            case "keyword" -> keywordEmotionAnalyzer;
            case "hybrid" -> hybridEmotionAnalyzer;
            default -> {
                log.warn("未知的情绪分析器类型: {}, 使用hybrid作为默认", type);
                yield hybridEmotionAnalyzer;
            }
        };
    }
}
