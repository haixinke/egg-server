package com.aicompanion.application.service.emotion;

import com.aicompanion.domain.dto.response.EmotionAdjustmentResult;
import com.aicompanion.domain.dto.response.EmotionAnalysis;

/**
 * 情绪适配服务接口
 *
 * 根据用户情绪动态调整AI回复风格
 *
 * @author AI Companion Team
 */
public interface EmotionAdapter {

    /**
     * 直接根据已分析的情绪结果调整AI回复风格（推荐使用，避免重复分析）
     *
     * @param emotionAnalysis 已完成的情绪分析结果
     * @param currentRationality 当前理性度（0-1）
     * @param currentEmpathy 当前共情度（0-1）
     * @param currentHumor 当前幽默度（0-1）
     * @return 调整后的性格参数
     */
    EmotionAdjustmentResult adjustByAnalysis(
            EmotionAnalysis emotionAnalysis,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    );

    /**
     * 根据用户消息调整AI回复风格（内部会调用情绪分析）
     *
     * @param userMessage 用户消息内容
     * @param currentRationality 当前理性度（0-1）
     * @param currentEmpathy 当前共情度（0-1）
     * @param currentHumor 当前幽默度（0-1）
     * @return 调整后的性格参数
     * @deprecated 使用 {@link #adjustByAnalysis(EmotionAnalysis, Double, Double, Double)} 代替
     */
    @Deprecated
    EmotionAdjustmentResult adjustAIResponseStyle(
            String userMessage,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    );

    /**
     * 直接根据已知的情绪类型调整AI回复风格
     *
     * @param emotionType 用户情绪类型（happy, sad, angry, neutral, lonely, anxious, grateful, confused, excited）
     * @param emotionScore 用户情绪分数（0-1）
     * @param currentRationality 当前理性度（0-1）
     * @param currentEmpathy 当前共情度（0-1）
     * @param currentHumor 当前幽默度（0-1）
     * @return 调整后的性格参数
     */
    EmotionAdjustmentResult adjustAIResponseStyleByEmotion(
            String emotionType,
            Double emotionScore,
            Double currentRationality,
            Double currentEmpathy,
            Double currentHumor
    );
}
