package com.aicompanion.domain.enums;

import lombok.Getter;

/**
 * 记忆关系类型枚举
 *
 * @author AI Companion Team
 */
@Getter
public enum RelationType {

    /**
     * 因果关系（有方向）
     * source_memory 导致 target_memory
     */
    CAUSE("cause", "因果关系"),

    /**
     * 时序关系
     * 两个记忆按时间先后发生
     */
    TEMPORAL("temporal", "时序关系"),

    /**
     * 实体关联
     * 两条记忆涉及同一实体（人/事/物）
     */
    ENTITY("entity", "实体关联");

    /**
     * 关系代码（存储在数据库）
     */
    private final String code;

    /**
     * 关系描述
     */
    private final String description;

    RelationType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据代码获取枚举
     *
     * @param code 关系代码
     * @return 对应的枚举值，未找到返回null
     */
    public static RelationType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (RelationType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 验证代码是否有效
     *
     * @param code 关系代码
     * @return true-有效，false-无效
     */
    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }
}
