package com.aicompanion.domain.enums;

import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 西方星座枚举
 *
 * 根据公历出生日期（月、日）计算星座
 *
 * @author AI Companion Team
 */
@Getter
public enum ZodiacSign {

    ARIES("ARIES", "白羊座", 3, 21, 4, 19,
            "充满活力和冒险精神，勇敢直率，行动力强。喜欢开拓创新，是天生的领导者。"),
    TAURUS("TAURUS", "金牛座", 4, 20, 5, 20,
            "稳重踏实，耐心坚韧，重视安全感。做事有条不紊，追求品质和稳定。"),
    GEMINI("GEMINI", "双子座", 5, 21, 6, 21,
            "聪明灵活，善于沟通，好奇心旺盛。思维敏捷，能快速适应各种环境。"),
    CANCER("CANCER", "巨蟹座", 6, 22, 7, 22,
            "温柔体贴，感情丰富，重视家庭。有强烈的保护欲，善解人意。"),
    LEO("LEO", "狮子座", 7, 23, 8, 22,
            "自信大方，热情开朗，天生具有领袖气质。慷慨豪爽，喜欢被认可。"),
    VIRGO("VIRGO", "处女座", 8, 23, 9, 22,
            "细心严谨，追求完美，分析能力强。注重细节，善于发现问题并解决。"),
    LIBRA("LIBRA", "天秤座", 9, 23, 10, 23,
            "优雅和谐，善于社交，追求公平。有审美天赋，注重平衡和美感。"),
    SCORPIO("SCORPIO", "天蝎座", 10, 24, 11, 22,
            "深邃神秘，洞察力强，意志坚定。感情专一，具有强大的内在力量。"),
    SAGITTARIUS("SAGITTARIUS", "射手座", 11, 23, 12, 21,
            "乐观开朗，热爱自由，追求真理。喜欢探索和冒险，视野开阔。"),
    CAPRICORN("CAPRICORN", "摩羯座", 12, 22, 1, 19,
            "务实稳重，有责任感，目标明确。勤奋努力，具有强大的意志力和毅力。"),
    AQUARIUS("AQUARIUS", "水瓶座", 1, 20, 2, 18,
            "独立创新，思想前卫，重视个性。善于思考，有独特的人道主义精神。"),
    PISCES("PISCES", "双鱼座", 2, 19, 3, 20,
            "富有想象力，感情细腻，善解人意。有艺术天赋，直觉敏锐，富有同理心。");

    /**
     * 英文标识（存储在数据库）
     */
    private final String code;

    /**
     * 中文名称
     */
    private final String chineseName;

    /**
     * 起始月份
     */
    private final int startMonth;

    /**
     * 起始日期
     */
    private final int startDay;

    /**
     * 结束月份
     */
    private final int endMonth;

    /**
     * 结束日期
     */
    private final int endDay;

    /**
     * 星座性格描述（用于提示词注入）
     */
    private final String description;

    ZodiacSign(String code, String chineseName, int startMonth, int startDay,
               int endMonth, int endDay, String description) {
        this.code = code;
        this.chineseName = chineseName;
        this.startMonth = startMonth;
        this.startDay = startDay;
        this.endMonth = endMonth;
        this.endDay = endDay;
        this.description = description;
    }

    /**
     * 根据月日计算星座
     *
     * @param month 月份（1-12）
     * @param day   日期
     * @return 对应的星座枚举
     */
    public static ZodiacSign fromDate(int month, int day) {
        for (ZodiacSign sign : values()) {
            if (sign.startMonth == sign.endMonth) {
                // 同月（不会出现这种情况，但防御性编码）
                if (month == sign.startMonth && day >= sign.startDay && day <= sign.endDay) {
                    return sign;
                }
            } else if (sign.startMonth > sign.endMonth) {
                // 跨年（摩羯座：12.22 - 1.19）
                if ((month == sign.startMonth && day >= sign.startDay)
                        || (month == sign.endMonth && day <= sign.endDay)) {
                    return sign;
                }
            } else {
                // 正常（startMonth < endMonth）
                if ((month == sign.startMonth && day >= sign.startDay)
                        || (month == sign.endMonth && day <= sign.endDay)
                        || (month > sign.startMonth && month < sign.endMonth)) {
                    return sign;
                }
            }
        }
        return null;
    }

    /**
     * 根据LocalDateTime计算星座
     *
     * @param dateTime 日期时间
     * @return 对应的星座枚举
     */
    public static ZodiacSign fromLocalDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return fromDate(dateTime.getMonthValue(), dateTime.getDayOfMonth());
    }

    /**
     * 根据英文标识获取枚举
     *
     * @param code 英文标识
     * @return 对应的星座枚举，未找到返回null
     */
    public static ZodiacSign fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (ZodiacSign sign : values()) {
            if (sign.code.equals(code)) {
                return sign;
            }
        }
        return null;
    }

    /**
     * 验证代码是否有效
     *
     * @param code 英文标识
     * @return true-有效，false-无效
     */
    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
