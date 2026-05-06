package com.aicompanion.application.service.growth;

import com.aicompanion.application.service.AiPetService;
import com.aicompanion.application.service.emotion.EmotionTypes;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * AI成长引擎实现类
 * <p>
 * 实现AI性格的动态成长逻辑，包括：
 * <ul>
 *     <li>基于情绪-性格影响矩阵的细粒度性格微调</li>
 *     <li>情绪强度和置信度加权的调整幅度</li>
 *     <li>Clamp机制（确保性格参数在0-1范围）</li>
 *     <li>经验值和等级更新</li>
 * </ul>
 * </p>
 * <p>
 * 性格调整公式：adjustment = emotionImpact × emotionScore × confidence × randomMagnitude
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GrowthEngineImpl implements GrowthEngine {

    private final AiPetService aiPetService;

    private static final double MIN_ADJUSTMENT = 0.01;
    private static final double MAX_ADJUSTMENT = 0.02;
    private static final int BASE_EXPERIENCE = 5;
    private static final int DEEP_CONVERSATION_BONUS = 5;

    private final Random random = new Random();

    /**
     * 情绪-性格影响矩阵
     * <p>
     * 每种情绪对三维性格（理性、共情、幽默）的影响权重。
     * 正值表示增加该维度，负值表示抑制该维度。
     * </p>
     * <pre>
     * 情绪       理性   共情   幽默   设计理由
     * sad       -0.3   1.0  -0.2   用户需要情感支持，少讲道理
     * lonely    -0.1   0.8   0.3   需要温暖，适当轻松缓解
     * anxious    0.2   0.9  -0.1   需要冷静分析+情感安抚
     * angry      0.3   0.5  -0.3   AI保持冷静理性，不讲笑话
     * happy     -0.1   0.3   0.8   分享喜悦，轻松愉快
     * excited   -0.2   0.4   0.9   高能量，活泼有趣
     * grateful  -0.1   0.6   0.4   温暖互动
     * confused   0.8   0.5  -0.2   需要清晰解释+耐心
     * neutral    0.1   0.1   0.1   平衡微调
     * </pre>
     * <p>
     * 数组索引：[0]=理性(rationality), [1]=共情(empathy), [2]=幽默(humor)
     * </p>
     */
    private static final Map<String, double[]> EMOTION_PERSONALITY_MATRIX = Map.of(
            EmotionTypes.SAD, new double[]{-0.3, 1.0, -0.2},
            EmotionTypes.LONELY, new double[]{-0.1, 0.8, 0.3},
            EmotionTypes.ANXIOUS, new double[]{0.2, 0.9, -0.1},
            EmotionTypes.ANGRY, new double[]{0.3, 0.5, -0.3},
            EmotionTypes.HAPPY, new double[]{-0.1, 0.3, 0.8},
            EmotionTypes.EXCITED, new double[]{-0.2, 0.4, 0.9},
            EmotionTypes.GRATEFUL, new double[]{-0.1, 0.6, 0.4},
            EmotionTypes.CONFUSED, new double[]{0.8, 0.5, -0.2},
            EmotionTypes.NEUTRAL, new double[]{0.1, 0.1, 0.1}
    );

    /** 未知情绪类型的默认影响（等同于neutral） */
    private static final double[] DEFAULT_IMPACT = new double[]{0.1, 0.1, 0.1};

    @Override
    public void growAfterChat(DialogueCompletedEvent event) {
        log.info("开始处理AI成长: aiPetId={}, userId={}", event.getAiPetId(), event.getUserId());

        try {
            event.validate();

            Map<String, Double> adjustments = calculatePersonalityAdjustments(event);

            boolean personalityUpdated = aiPetService.updatePersonality(
                    event.getAiPetId(),
                    adjustments.getOrDefault("rationality", 0.0),
                    adjustments.getOrDefault("empathy", 0.0),
                    adjustments.getOrDefault("humor", 0.0)
            );

            if (personalityUpdated) {
                log.info("AI性格更新成功: aiPetId={}, adjustments={}", event.getAiPetId(), adjustments);
            } else {
                log.warn("AI性格更新失败（乐观锁冲突）: aiPetId={}", event.getAiPetId());
            }

            //TODO 经验值计算
//            int experience = calculateExperience(event);
//            boolean experienceUpdated = aiPetService.addExperience(event.getAiPetId(), experience);
//
//            if (experienceUpdated) {
//                log.info("AI经验值增加成功: aiPetId={}, experience={}", event.getAiPetId(), experience);
//            } else {
//                log.warn("AI经验值增加失败（乐观锁冲突）: aiPetId={}", event.getAiPetId());
//            }

        } catch (Exception e) {
            log.error("AI成长处理失败: aiPetId={}, error={}", event.getAiPetId(), e.getMessage(), e);
        }
    }

    /**
     * 计算性格调整值
     * <p>
     * 综合以下因素计算性格调整：
     * <ol>
     *     <li>情绪类型 → 情绪-性格影响矩阵，每种情绪有独立的三维影响权重</li>
     *     <li>情绪强度（emotionScore 0-1）→ 强情绪产生更大的性格变化</li>
     *     <li>分析置信度（confidence 0-1）→ 低置信度时减小调整幅度</li>
     *     <li>随机因子 → 增加成长的不可预测性</li>
     * </ol>
     * </p>
     * <p>
     * 核心公式：adjustment = emotionImpact × emotionScore × confidence × randomMagnitude
     * </p>
     */
    private Map<String, Double> calculatePersonalityAdjustments(DialogueCompletedEvent event) {
        Map<String, Double> adjustments = new HashMap<>();
        double rationalityDelta = 0.0;
        double empathyDelta = 0.0;
        double humorDelta = 0.0;

        // 1. 基于情绪影响矩阵调整
        var emotionAnalysis = event.getEmotionAnalysis();
        if (emotionAnalysis != null && emotionAnalysis.getEmotionType() != null) {
            String emotionType = emotionAnalysis.getEmotionType().toLowerCase();
            double[] impact = EMOTION_PERSONALITY_MATRIX.getOrDefault(emotionType, DEFAULT_IMPACT);

            double intensity = emotionAnalysis.getEmotionScore() != null
                    ? emotionAnalysis.getEmotionScore() : 0.5;
            double confidence = emotionAnalysis.getConfidence() != null
                    ? emotionAnalysis.getConfidence() : 1.0;
            double magnitude = getRandomAdjustment();

            double emotionRationality = impact[0] * intensity * confidence * magnitude;
            double emotionEmpathy = impact[1] * intensity * confidence * magnitude;
            double emotionHumor = impact[2] * intensity * confidence * magnitude;

            rationalityDelta += emotionRationality;
            empathyDelta += emotionEmpathy;
            humorDelta += emotionHumor;

            log.debug("情绪影响: type={}, impact=[{},{},{}], intensity={}, confidence={}, magnitude={}, "
                            + "delta=[{}, {}, {}]",
                    emotionType, impact[0], impact[1], impact[2],
                    intensity, confidence, magnitude,
                    emotionRationality, emotionEmpathy, emotionHumor);
        }

        // 2. 随机微调（增加成长的不可预测性）
        rationalityDelta += (random.nextDouble() - 0.5) * MIN_ADJUSTMENT;

        adjustments.put("rationality", rationalityDelta);
        adjustments.put("empathy", empathyDelta);
        adjustments.put("humor", humorDelta);

        log.debug("性格调整值: rationality={}, empathy={}, humor={}",
                rationalityDelta, empathyDelta, humorDelta);

        return adjustments;
    }

    private int calculateExperience(DialogueCompletedEvent event) {
        int experience = BASE_EXPERIENCE;

        if (event.isDeepConversation()) {
            experience += DEEP_CONVERSATION_BONUS;
            log.debug("深度对话额外奖励: +{}", DEEP_CONVERSATION_BONUS);
        }

        if (event.getEmotionAnalysis() != null
                && event.getEmotionAnalysis().getEmotionScore() != null
                && event.getEmotionAnalysis().getEmotionScore() > 0.8) {
            experience += 2;
            log.debug("高情绪强度奖励: +2");
        }

        log.debug("本次对话经验值: {}", experience);
        return experience;
    }

    private double getRandomAdjustment() {
        return MIN_ADJUSTMENT + random.nextDouble() * (MAX_ADJUSTMENT - MIN_ADJUSTMENT);
    }
}
