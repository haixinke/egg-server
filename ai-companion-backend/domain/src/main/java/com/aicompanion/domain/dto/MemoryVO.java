package com.aicompanion.domain.dto;

import com.aicompanion.domain.enums.MemoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 记忆视图对象
 *
 * 用于返回给前端的记忆数据
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryVO {

    /**
     * 记忆ID
     */
    private Long id;

    /**
     * 来源对话ID（用于信息追踪）
     */
    private Long conversationId;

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
     * 重要性分数
     */
    private Double importance;

    /**
     * 被提及次数
     */
    private Integer mentionedCount;

    /**
     * 最后提及时间
     */
    private LocalDateTime lastMentionedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 从实体转换为VO
     *
     * @param memory 记忆实体
     * @return MemoryVO
     */
    public static MemoryVO fromEntity(com.aicompanion.domain.entity.Memory memory) {
        return MemoryVO.builder()
                .id(memory.getId())
                .conversationId(memory.getConversationId())
                .memoryType(memory.getMemoryTypeEnum())
                .subject(memory.getSubject())
                .content(memory.getContent())
                .importance(memory.getImportance())
                .mentionedCount(memory.getMentionedCount())
                .lastMentionedAt(memory.getLastMentionedAt())
                .createdAt(memory.getCreatedAt())
                .updatedAt(memory.getUpdatedAt())
                .build();
    }
}
