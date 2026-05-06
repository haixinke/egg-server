package com.aicompanion.application.service.emotion;

import java.util.List;
import java.util.Map;

/**
 * 情绪类型常量
 *
 * 统一管理所有支持的情绪类型，LLM提示词和情绪适配器引用同一份常量，避免不一致
 *
 * @author AI Companion Team
 */
public final class EmotionTypes {

    private EmotionTypes() {}

    // ========== 情绪类型常量 ==========

    public static final String HAPPY = "happy";
    public static final String SAD = "sad";
    public static final String ANGRY = "angry";
    public static final String NEUTRAL = "neutral";
    public static final String LONELY = "lonely";
    public static final String ANXIOUS = "anxious";
    public static final String GRATEFUL = "grateful";
    public static final String CONFUSED = "confused";
    public static final String EXCITED = "excited";

    // ========== 情绪分组（用于适配策略映射） ==========

    /** 难过系：提升共情，降低理性 */
    public static final List<String> SAD_GROUP = List.of(SAD, LONELY, ANXIOUS);
    /** 开心系：提升共情和幽默 */
    public static final List<String> HAPPY_GROUP = List.of(HAPPY, EXCITED, GRATEFUL);

    /** 所有支持的情绪类型 */
    public static final List<String> ALL_TYPES = List.of(
            HAPPY, SAD, ANGRY, NEUTRAL, LONELY, ANXIOUS, GRATEFUL, CONFUSED, EXCITED
    );

    // ========== 情绪类型 → 中文标签映射 ==========

    private static final Map<String, String> CHINESE_LABELS = Map.of(
            SAD, "难过",
            LONELY, "孤独",
            ANXIOUS, "焦虑",
            HAPPY, "开心",
            EXCITED, "兴奋",
            GRATEFUL, "感恩",
            ANGRY, "生气",
            CONFUSED, "困惑",
            NEUTRAL, "平静"
    );

    /**
     * 获取情绪类型的中文标签
     */
    public static String getChineseLabel(String emotionType) {
        if (emotionType == null) {
            return NEUTRAL;
        }
        return CHINESE_LABELS.getOrDefault(emotionType.toLowerCase(), emotionType);
    }

    /**
     * 判断是否为已知情绪类型
     */
    public static boolean isKnownType(String emotionType) {
        if (emotionType == null) {
            return false;
        }
        return ALL_TYPES.contains(emotionType.toLowerCase());
    }
}
