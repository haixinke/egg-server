package com.aicompanion.domain.dto;

import com.aicompanion.domain.enums.RelationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 记忆边视图对象
 *
 * 用于记忆图谱中的边（关系）表示
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryEdgeVO {

    /**
     * 边ID（关系ID）
     */
    private Long id;

    /**
     * 源节点ID（源记忆ID）
     */
    private Long source;

    /**
     * 目标节点ID（目标记忆ID）
     */
    private Long target;

    /**
     * 关系类型
     */
    private RelationType relationType;

    /**
     * 边标签（用于显示）
     */
    private String label;

    /**
     * 边权重（用于粗细表示）
     */
    private Double weight;
}
