package com.aicompanion.domain.dto;

import com.aicompanion.domain.enums.MemoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 记忆节点视图对象
 *
 * 用于记忆图谱中的节点表示
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryNodeVO {

    /**
     * 节点ID（记忆ID）
     */
    private Long id;

    /**
     * 节点标签（用于显示）
     */
    private String label;

    /**
     * 记忆类型
     */
    private MemoryType memoryType;

    /**
     * 记忆主体
     */
    private String subject;

    /**
     * 记忆内容
     */
    private String content;

    /**
     * 重要性分数（影响节点大小）
     */
    private Double importance;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 节点大小（根据重要性计算）
     */
    private Integer size;

    /**
     * 节点颜色（根据类型区分）
     */
    private String color;
}
