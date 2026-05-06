package com.aicompanion.application.service.impl.emotion;

import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Message;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 关键词情绪分析器
 *
 * 基于关键词匹配的简单情绪分析，作为LLM分析的降级方案
 *
 * TODO: 关键词列表目前硬编码在代码中，后续考虑外置到数据库或配置文件，支持动态管理
 *
 * @author AI Companion Team
 */
@Component
public class KeywordEmotionAnalyzer implements EmotionAnalyzer {

    private static final List<String> HAPPY_KEYWORDS = Arrays.asList(
            "开心", "快乐", "高兴", "喜欢", "爱", "棒", "好", "幸福", "感谢", "谢谢"
    );
    private static final List<String> SAD_KEYWORDS = Arrays.asList(
            "难过", "伤心", "痛苦", "讨厌", "恨", "坏", "差", "失望", "悲伤"
    );
    private static final List<String> ANGRY_KEYWORDS = Arrays.asList(
            "生气", "愤怒", "火大", "气死", "烦", "烦躁"
    );

    @Override
    public EmotionAnalysis analyze(String userMessage, List<Message> recentHistory) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return EmotionAnalysis.builder()
                    .emotionType("neutral")
                    .emotionScore(0.0)
                    .confidence(1.0)
                    .analyzerType(getType())
                    .build();
        }

        String lowerContent = userMessage.toLowerCase();

        int happyCount = (int) HAPPY_KEYWORDS.stream().filter(lowerContent::contains).count();
        int sadCount = (int) SAD_KEYWORDS.stream().filter(lowerContent::contains).count();
        int angryCount = (int) ANGRY_KEYWORDS.stream().filter(lowerContent::contains).count();

        String emotionType;
        double emotionScore;

        if (happyCount > sadCount && happyCount > angryCount) {
            emotionType = "happy";
            emotionScore = Math.min(0.5 + happyCount * 0.15, 1.0);
        } else if (angryCount > sadCount) {
            emotionType = "angry";
            emotionScore = Math.min(0.5 + angryCount * 0.15, 1.0);
        } else if (sadCount > 0) {
            emotionType = "sad";
            emotionScore = Math.min(0.5 + sadCount * 0.15, 1.0);
        } else {
            emotionType = "neutral";
            emotionScore = 0.3;
        }

        return EmotionAnalysis.builder()
                .emotionType(emotionType)
                .emotionScore(emotionScore)
                .confidence(0.6) // 关键词匹配置信度较低
                .analyzerType(getType())
                .build();
    }

    @Override
    public String getType() {
        return "keyword";
    }
}
