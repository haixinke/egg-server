package com.aicompanion.application.service.impl.emotion;

import com.aicompanion.application.config.EmotionAnalysisProperties;
import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 混合情绪分析器
 *
 * 优先使用LLM分析，失败时降级到关键词匹配
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class HybridEmotionAnalyzer implements EmotionAnalyzer {

    private final LLMEmotionAnalyzer llmAnalyzer;
    private final KeywordEmotionAnalyzer keywordAnalyzer;
    private final double fallbackConfidenceThreshold;

    public HybridEmotionAnalyzer(LLMEmotionAnalyzer llmAnalyzer,
                                 KeywordEmotionAnalyzer keywordAnalyzer,
                                 EmotionAnalysisProperties properties) {
        this.llmAnalyzer = llmAnalyzer;
        this.keywordAnalyzer = keywordAnalyzer;
        this.fallbackConfidenceThreshold = properties.getLlm().getFallbackConfidenceThreshold();
    }

    @Override
    public EmotionAnalysis analyze(String userMessage, List<Message> recentHistory) {
        long start = System.currentTimeMillis();
        try {
            EmotionAnalysis llmResult = llmAnalyzer.analyze(userMessage, recentHistory);
            log.info("[PERF]   情绪分析-LLM耗时: {}ms", System.currentTimeMillis() - start);

            // 如果LLM分析置信度过低，使用关键词结果
            if (llmResult.getConfidence() != null && llmResult.getConfidence() < fallbackConfidenceThreshold) {
                log.debug("LLM分析置信度过低({}) < 阈值({}), 降级到关键词分析",
                        llmResult.getConfidence(), fallbackConfidenceThreshold);
                return keywordAnalyzer.analyze(userMessage, recentHistory);
            }

            return llmResult;
        } catch (Exception e) {
            log.warn("[PERF]   情绪分析-LLM异常({}ms)，降级到关键词: {}", System.currentTimeMillis() - start, e.getMessage());
            return keywordAnalyzer.analyze(userMessage, recentHistory);
        }
    }

    @Override
    public String getType() {
        return "hybrid";
    }
}
