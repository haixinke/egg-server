package com.aicompanion.domain.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 记忆创建事件
 * <p>
 * 当新的记忆被提取并保存后发布此事件，可用于触发基于记忆的成长逻辑
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryCreatedEvent {

    /**
     * AI宠物ID
     */
    private Long aiPetId;

    /**
     * 记忆ID
     */
    private Long memoryId;

    /**
     * 记忆类型：fact-事实, emotion-情感, event-事件
     */
    private String memoryType;

    /**
     * 记忆主体
     */
    private String subject;

    /**
     * 记忆内容
     */
    private String content;

    /**
     * 记忆重要性（0-1）
     */
    private Double importance;

    /**
     * 事件发生时间
     */
    private LocalDateTime timestamp;

    /**
     * 验证事件数据的完整性
     */
    public void validate() {
        Objects.requireNonNull(aiPetId, "aiPetId cannot be null");
        Objects.requireNonNull(memoryId, "memoryId cannot be null");
        Objects.requireNonNull(memoryType, "memoryType cannot be null");
        Objects.requireNonNull(content, "content cannot be null");

        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }

        log.debug("MemoryCreatedEvent validated: aiPetId={}, memoryId={}, memoryType={}",
                aiPetId, memoryId, memoryType);
    }

    /**
     * 判断记忆是否为高重要性（importance > 0.7）
     */
    public boolean isHighImportance() {
        return importance != null && importance > 0.7;
    }

    /**
     * 判断记忆是否为情感类型
     */
    public boolean isEmotionMemory() {
        return "emotion".equalsIgnoreCase(memoryType);
    }

    /**
     * 判断记忆是否为事实类型
     */
    public boolean isFactMemory() {
        return "fact".equalsIgnoreCase(memoryType);
    }

    /**
     * 判断记忆是否为事件类型
     */
    public boolean isEventMemory() {
        return "event".equalsIgnoreCase(memoryType);
    }
}
