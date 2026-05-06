package com.aicompanion.application.service.impl.emotion;

import com.aicompanion.application.service.MessageService;
import com.aicompanion.application.service.emotion.EmotionAdapter;
import com.aicompanion.application.service.emotion.EmotionTypes;
import com.aicompanion.domain.dto.response.EmotionAdjustmentResult;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * 情绪适配服务实现类
 *
 * 根据用户情绪动态调整AI回复风格，实现温暖度/理性度动态平衡
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class EmotionAdapterImpl implements EmotionAdapter {

    private final MessageService messageService;

    // 情绪适配配置常量
    private static final double SAD_EMPATHY_BOOST = 0.3;
    private static final double SAD_RATIONALITY_DROP = 0.2;
    private static final double SAD_HUMOR_DROP = 0.1;

    private static final double HAPPY_EMPATHY_BOOST = 0.2;
    private static final double HAPPY_HUMOR_BOOST = 0.2;
    private static final double HAPPY_RATIONALITY_DROP = 0.1;

    private static final double ANGRY_RATIONALITY_BOOST = 0.3;
    private static final double ANGRY_EMPATHY_BOOST = 0.1;
    private static final double ANGRY_HUMOR_DROP = 0.3;

    public EmotionAdapterImpl(@Lazy MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public EmotionAdjustmentResult adjustByAnalysis(
            EmotionAnalysis emotionAnalysis,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    ) {
        if (emotionAnalysis == null || emotionAnalysis.getEmotionType() == null) {
            log.warn("情绪分析结果为空，保持原有性格参数");
            return EmotionAdjustmentResult.builder()
                    .userEmotionType(EmotionTypes.NEUTRAL)
                    .userEmotionScore(0.0)
                    .adjustedRationality(currentRationality)
                    .adjustedEmpathy(currentEmpathy)
                    .adjustedHumor(currentHumor)
                    .adjustmentReason("情绪分析结果为空，保持原有性格风格")
                    .build();
        }

        log.debug("根据情绪分析结果调整AI风格: type={}, score={}, analyzer={}",
                emotionAnalysis.getEmotionType(),
                emotionAnalysis.getEmotionScore(),
                emotionAnalysis.getAnalyzerType());

        return adjustAIResponseStyleByEmotion(
                emotionAnalysis.getEmotionType(),
                emotionAnalysis.getEmotionScore(),
                currentRationality,
                currentEmpathy,
                currentHumor
        );
    }

    @Override
    @Deprecated
    public EmotionAdjustmentResult adjustAIResponseStyle(
            String userMessage,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    ) {
        log.debug("开始情绪适配，用户消息: {}", userMessage);

        EmotionAnalysis emotionAnalysis = messageService.analyzeEmotion(userMessage);

        return adjustByAnalysis(emotionAnalysis, currentRationality, currentEmpathy, currentHumor);
    }

    @Override
    public EmotionAdjustmentResult adjustAIResponseStyleByEmotion(
            String emotionType,
            Double emotionScore,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    ) {
        log.debug("根据情绪调整AI风格: emotionType={}, emotionScore={}", emotionType, emotionScore);

        double adjustedRationality = currentRationality;
        double adjustedEmpathy = currentEmpathy;
        double adjustedHumor = currentHumor;
        String reason = "";

        String normalizedType = emotionType.toLowerCase();

        if (EmotionTypes.SAD_GROUP.contains(normalizedType)) {
            // 难过/孤独/焦虑：提升共情，降低理性，减少幽默
            adjustedEmpathy = adjustValue(currentEmpathy, SAD_EMPATHY_BOOST * emotionScore);
            adjustedRationality = adjustValue(currentRationality, -SAD_RATIONALITY_DROP * emotionScore);
            adjustedHumor = adjustValue(currentHumor, -SAD_HUMOR_DROP * emotionScore);
            reason = String.format("检测到用户%s（分数: %.2f），提升共情度给予支持，降低理性度更加感性",
                    EmotionTypes.getChineseLabel(emotionType), emotionScore);
        } else if (EmotionTypes.HAPPY_GROUP.contains(normalizedType)) {
            // 开心/兴奋/感恩：提升共情和幽默
            adjustedEmpathy = adjustValue(currentEmpathy, HAPPY_EMPATHY_BOOST * emotionScore);
            adjustedHumor = adjustValue(currentHumor, HAPPY_HUMOR_BOOST * emotionScore);
            adjustedRationality = adjustValue(currentRationality, -HAPPY_RATIONALITY_DROP * emotionScore);
            reason = String.format("检测到用户%s（分数: %.2f），提升幽默度保持轻松，共情分享快乐",
                    EmotionTypes.getChineseLabel(emotionType), emotionScore);
        } else {
            switch (normalizedType) {
                case EmotionTypes.ANGRY -> {
                    // 生气：提升理性，保持共情，降低幽默
                    adjustedRationality = adjustValue(currentRationality, ANGRY_RATIONALITY_BOOST * emotionScore);
                    adjustedEmpathy = adjustValue(currentEmpathy, ANGRY_EMPATHY_BOOST * emotionScore);
                    adjustedHumor = adjustValue(currentHumor, -ANGRY_HUMOR_DROP * emotionScore);
                    reason = String.format("检测到用户%s（分数: %.2f），提升理性度帮助冷静，理解用户愤怒并给予支持",
                            EmotionTypes.getChineseLabel(emotionType), emotionScore);
                }
                case EmotionTypes.NEUTRAL -> {
                    adjustedRationality = adjustValue(currentRationality, 0.02);
                    adjustedEmpathy = adjustValue(currentEmpathy, 0.02);
                    adjustedHumor = adjustValue(currentHumor, 0.02);
                    reason = "用户情绪平静，保持AI原有性格风格";
                }
                case EmotionTypes.CONFUSED -> {
                    // 困惑：提升理性帮助分析，保持共情
                    adjustedRationality = adjustValue(currentRationality, 0.15 * emotionScore);
                    adjustedEmpathy = adjustValue(currentEmpathy, 0.1 * emotionScore);
                    reason = String.format("检测到用户%s（分数: %.2f），提升理性度帮助分析问题",
                            EmotionTypes.getChineseLabel(emotionType), emotionScore);
                }
                default -> {
                    log.warn("未知情绪类型: {}，保持原有性格参数", emotionType);
                    reason = "未知情绪类型，保持原有性格风格";
                }
            }
        }

        adjustedRationality = clamp(adjustedRationality);
        adjustedEmpathy = clamp(adjustedEmpathy);
        adjustedHumor = clamp(adjustedHumor);

        log.debug("情绪适配完成: rationality={}->{}, empathy={}->{}, humor={}->{}",
                currentRationality, adjustedRationality,
                currentEmpathy, adjustedEmpathy,
                currentHumor, adjustedHumor);

        return EmotionAdjustmentResult.builder()
                .userEmotionType(emotionType)
                .userEmotionScore(emotionScore)
                .adjustedRationality(adjustedRationality)
                .adjustedEmpathy(adjustedEmpathy)
                .adjustedHumor(adjustedHumor)
                .adjustmentReason(reason)
                .build();
    }

    private double adjustValue(double currentValue, double delta) {
        return currentValue + delta;
    }

    private double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
