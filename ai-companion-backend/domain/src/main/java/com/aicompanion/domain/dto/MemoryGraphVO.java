package com.aicompanion.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 记忆图谱视图对象
 *
 * 用于返回给前端的记忆图谱数据
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryGraphVO {

    /**
     * 节点列表
     */
    private List<MemoryNodeVO> nodes;

    /**
     * 边列表
     */
    private List<MemoryEdgeVO> edges;

    /**
     * 节点总数
     */
    private Integer nodeCount;

    /**
     * 边总数
     */
    private Integer edgeCount;

    /**
     * 创建带有计数的图谱对象
     */
    public static MemoryGraphVO of(List<MemoryNodeVO> nodes, List<MemoryEdgeVO> edges) {
        return MemoryGraphVO.builder()
                .nodes(nodes)
                .edges(edges)
                .nodeCount(nodes != null ? nodes.size() : 0)
                .edgeCount(edges != null ? edges.size() : 0)
                .build();
    }
}
