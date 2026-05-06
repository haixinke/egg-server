package com.aicompanion.domain.model.base;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 基础实体类
 * 所有实体类都应该继承此类
 *
 * @author AI Companion Team
 */
@Data
public abstract class BaseEntity {

    /**
     * 主键ID（自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 创建时间（插入时自动填充）
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间（插入和更新时自动填充）
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记（0=未删除，1=已删除）
     * 注意：数据库表中暂无此字段，不使用@TableLogic注解
     */
    // @TableLogic  // 暂时禁用，数据库表中没有 is_deleted 字段
    @TableField(value = "is_deleted", exist = false)
    private Boolean isDeleted;
}
