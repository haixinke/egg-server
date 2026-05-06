package com.aicompanion.domain.entity;

import com.aicompanion.domain.enums.RelationType;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 记忆关联实体类
 *
 * 存储记忆之间的语义关系，用于构建记忆图谱
 * 支持因果、时序、实体关联三种关系类型
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_memory_relation")
public class MemoryRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 源记忆ID
     */
    @TableField("source_memory_id")
    @NotNull(message = "源记忆ID不能为空")
    private Long sourceMemoryId;

    /**
     * 目标记忆ID
     */
    @TableField("target_memory_id")
    @NotNull(message = "目标记忆ID不能为空")
    private Long targetMemoryId;

    /**
     * 关系类型（cause/temporal/entity）
     */
    @TableField("relation_type")
    @NotNull(message = "关系类型不能为空")
    @Size(max = 32, message = "关系类型长度不能超过32")
    private String relationType;

    /**
     * 关联理由（LLM提取时给出的原因，用于调试和评估）
     */
    @TableField("reason")
    @Size(max = 256, message = "关联理由长度不能超过256")
    private String reason;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取关系类型枚举
     *
     * @return RelationType枚举，如果类型无效返回null
     */
    public RelationType getRelationTypeEnum() {
        return RelationType.fromCode(relationType);
    }

    /**
     * 设置关系类型（通过枚举）
     *
     * @param type RelationType枚举
     */
    public void setRelationTypeEnum(RelationType type) {
        if (type != null) {
            this.relationType = type.getCode();
        }
    }

    /**
     * 验证关联的有效性
     * 源记忆ID和目标记忆ID不能相同
     *
     * @return true-有效，false-无效
     */
    public boolean isValid() {
        return sourceMemoryId != null
            && targetMemoryId != null
            && !sourceMemoryId.equals(targetMemoryId)
            && relationType != null
            && RelationType.isValid(relationType);
    }

    /**
     * 获取关联摘要（用于日志和调试）
     *
     * @return 关联摘要字符串
     */
    public String getSummary() {
        return String.format("MemoryRelation[id=%d, source=%d, target=%d, type=%s, reason=%s]",
            id, sourceMemoryId, targetMemoryId, relationType, reason);
    }

    /**
     * 创建因果关系的Builder辅助方法
     */
    public static MemoryRelationBuilder causeRelation(Long sourceId, Long targetId, String reason) {
        return MemoryRelation.builder()
            .sourceMemoryId(sourceId)
            .targetMemoryId(targetId)
            .relationType(RelationType.CAUSE.getCode())
            .reason(reason);
    }

    /**
     * 创建时序关系的Builder辅助方法
     */
    public static MemoryRelationBuilder temporalRelation(Long sourceId, Long targetId, String reason) {
        return MemoryRelation.builder()
            .sourceMemoryId(sourceId)
            .targetMemoryId(targetId)
            .relationType(RelationType.TEMPORAL.getCode())
            .reason(reason);
    }

    /**
     * 创建实体关联的Builder辅助方法
     */
    public static MemoryRelationBuilder entityRelation(Long sourceId, Long targetId, String reason) {
        return MemoryRelation.builder()
            .sourceMemoryId(sourceId)
            .targetMemoryId(targetId)
            .relationType(RelationType.ENTITY.getCode())
            .reason(reason);
    }
}
