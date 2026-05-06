package com.aicompanion.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对话会话实体类
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_conversation")
public class Conversation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * AI宠物ID
     */
    @TableField("ai_pet_id")
    @NotNull(message = "AI宠物ID不能为空")
    private Long aiPetId;

    /**
     * 会话标题（自动生成或用户编辑）
     */
    @TableField("title")
    @Size(max = 256, message = "标题长度不能超过256")
    private String title;

    /**
     * 消息数量
     */
    @TableField("message_count")
    @NotNull(message = "消息数量不能为空")
    private Integer messageCount;

    /**
     * 最后一条消息时间
     */
    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 最新情绪类型（异步分析缓存）
     */
    @TableField("latest_emotion_type")
    private String latestEmotionType;

    /**
     * 最新情绪分数（异步分析缓存，0-1）
     */
    @TableField("latest_emotion_score")
    private BigDecimal latestEmotionScore;

    /**
     * 最新情绪分析原因（异步分析缓存）
     */
    @TableField("latest_emotion_reason")
    private String latestEmotionReason;

    /**
     * 最新情绪分析置信度（异步分析缓存，0-1）
     */
    @TableField("latest_emotion_confidence")
    private BigDecimal latestEmotionConfidence;

    /**
     * 最新情绪更新时间
     */
    @TableField("latest_emotion_updated_at")
    private LocalDateTime latestEmotionUpdatedAt;

    /**
     * 增加消息计数
     */
    public void incrementMessageCount() {
        this.messageCount = (this.messageCount == null ? 0 : this.messageCount) + 1;
        this.lastMessageAt = LocalDateTime.now();
    }

    /**
     * 减少消息计数
     */
    public void decrementMessageCount() {
        this.messageCount = Math.max(0, (this.messageCount == null ? 0 : this.messageCount) - 1);
    }

    /**
     * 是否有缓存的异步情绪分析结果
     *
     * @return true 如果有缓存的情绪类型和更新时间
     */
    public boolean hasStoredEmotion() {
        return latestEmotionType != null && latestEmotionUpdatedAt != null;
    }
}
