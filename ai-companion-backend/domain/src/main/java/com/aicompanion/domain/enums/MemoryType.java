package com.aicompanion.domain.enums;

import lombok.Getter;

/**
 * 记忆类型枚举
 *
 * @author AI Companion Team
 */
@Getter
public enum MemoryType {

    /**
     * 事实记忆
     * 用户告诉AI的客观事实，如姓名、年龄、职业、爱好等
     */
    FACT("fact", "事实记忆"),

    /**
     * 情感记忆
     * 用户表达的情感、情绪、感受等
     */
    EMOTION("emotion", "情感记忆"),

    /**
     * 事件记忆
     * 发生的具体事件、经历、故事等
     */
    EVENT("event", "事件记忆");

    /**
     * 类型代码（存储在数据库）
     */
    private final String code;

    /**
     * 类型描述
     */
    private final String description;

    MemoryType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据代码获取枚举
     *
     * @param code 类型代码
     * @return 对应的枚举值，未找到返回null
     */
    public static MemoryType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (MemoryType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 验证代码是否有效
     *
     * @param code 类型代码
     * @return true-有效，false-无效
     */
    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
