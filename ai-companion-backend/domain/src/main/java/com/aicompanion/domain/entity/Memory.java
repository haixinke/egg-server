package com.aicompanion.domain.entity;

import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.handler.VectorTypeHandler;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 记忆实体类
 *
 * 存储AI对用户的记忆，包括事实、情感、事件三种类型
 * 支持向量相似度搜索（使用pgvector扩展）
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "t_memory", autoResultMap = true)
public class Memory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * AI宠物ID
     */
    @TableField("ai_pet_id")
    @NotNull(message = "AI宠物ID不能为空")
    private Long aiPetId;

    /**
     * 记忆类型（fact/emotion/event）
     */
    @TableField("memory_type")
    @NotNull(message = "记忆类型不能为空")
    private String memoryType;

    /**
     * 来源对话ID（用于信息追踪，可为null）
     */
    @TableField("conversation_id")
    private Long conversationId;

    /**
     * 记忆主体（人物、地点、事物等）
     * 例如：用户、公司、家人
     */
    @TableField("subject")
    @Size(max = 256, message = "记忆主体长度不能超过256")
    private String subject;

    /**
     * 记忆内容（详细描述）
     */
    @TableField("content")
    @NotBlank(message = "记忆内容不能为空")
    private String content;

    /**
     * 重要性分数（0到1）
     * 影响记忆检索的优先级
     */
    @TableField("importance")
    @DecimalMin(value = "0.0", message = "重要性最小为0")
    @DecimalMax(value = "1.0", message = "重要性最大为1")
    private Double importance;

    /**
     * 向量嵌入（1024维向量）
     * 用于语义相似度搜索（pgvector）
     *
     * 注意：在Java中使用float[]存储，
     * 在Mapper层通过自定义类型处理器转换为PostgreSQL的VECTOR类型
     */
    @TableField(value = "vector_embedding", typeHandler = VectorTypeHandler.class)
    private float[] vectorEmbedding;

    /**
     * 被提及次数
     * 影响重要性更新
     */
    @TableField("mentioned_count")
    private Integer mentionedCount;

    /**
     * 最后一次被提及的时间
     */
    @TableField("last_mentioned_at")
    private LocalDateTime lastMentionedAt;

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
     * 获取记忆类型枚举
     *
     * @return MemoryType枚举，如果类型无效返回null
     */
    public MemoryType getMemoryTypeEnum() {
        return MemoryType.fromCode(memoryType);
    }

    /**
     * 设置记忆类型（通过枚举）
     *
     * @param type MemoryType枚举
     */
    public void setMemoryTypeEnum(MemoryType type) {
        if (type != null) {
            this.memoryType = type.getCode();
        }
    }

    /**
     * 判断是否为事实记忆
     */
    public boolean isFact() {
        return MemoryType.FACT.getCode().equals(memoryType);
    }

    /**
     * 判断是否为情感记忆
     */
    public boolean isEmotion() {
        return MemoryType.EMOTION.getCode().equals(memoryType);
    }

    /**
     * 判断是否为事件记忆
     */
    public boolean isEvent() {
        return MemoryType.EVENT.getCode().equals(memoryType);
    }

    /**
     * 获取重要性分数（带默认值）
     *
     * @return 重要性分数，默认0.5
     */
    public double getImportance() {
        if (importance == null) {
            return 0.5;
        }
        return importance;
    }

    /**
     * 获取提及次数（带默认值）
     *
     * @return 提及次数，默认0
     */
    public int getMentionedCount() {
        if (mentionedCount == null) {
            return 0;
        }
        return mentionedCount;
    }

    /**
     * 增加提及次数
     *
     * @param count 增加的数量
     */
    public void incrementMentionCount(int count) {
        if (mentionedCount == null) {
            mentionedCount = 0;
        }
        this.mentionedCount = mentionedCount + count;
        this.lastMentionedAt = LocalDateTime.now();
    }

    /**
     * 更新重要性分数
     *
     * @param newImportance 新的重要性分数（会自动限制在0-1范围）
     */
    public void updateImportance(double newImportance) {
        // Clamp到0-1范围
        this.importance = Math.max(0.0, Math.min(1.0, newImportance));
    }

    /**
     * 计算时间衰减后的重要性
     * 使用指数衰减，半衰期为7天
     *
     * @return 衰减后的重要性分数
     */
    public double calculateDecayedImportance() {
        if (createdAt == null) {
            return getImportance();
        }

        long daysSinceCreated = java.time.temporal.ChronoUnit.DAYS.between(
            createdAt,
            LocalDateTime.now()
        );

        // 指数衰减：7天半衰期
        double decayFactor = Math.exp(-daysSinceCreated / 7.0);

        return getImportance() * decayFactor;
    }

    /**
     * 获取向量嵌入的维度
     *
     * @return 向量维度，如果向量未初始化返回0
     */
    public int getVectorDimension() {
        if (vectorEmbedding == null) {
            return 0;
        }
        return vectorEmbedding.length;
    }

    /**
     * 判断向量是否已初始化
     *
     * @return true-向量已初始化，false-向量未初始化
     */
    public boolean hasVectorEmbedding() {
        return vectorEmbedding != null && vectorEmbedding.length > 0;
    }

    /**
     * 获取记忆摘要（用于日志和调试）
     *
     * @return 记忆摘要字符串
     */
    public String getSummary() {
        return String.format("Memory[id=%d, type=%s, subject=%s, importance=%.2f]",
            id, memoryType, subject, getImportance());
    }

    /**
     * 创建事实记忆的Builder辅助方法
     */
    public static MemoryBuilder factMemory(Long aiPetId, String subject, String content) {
        return Memory.builder()
            .aiPetId(aiPetId)
            .memoryType(MemoryType.FACT.getCode())
            .subject(subject)
            .content(content)
            .importance(0.5)
            .mentionedCount(0);
    }

    /**
     * 创建情感记忆的Builder辅助方法
     */
    public static MemoryBuilder emotionMemory(Long aiPetId, String subject, String content) {
        return Memory.builder()
            .aiPetId(aiPetId)
            .memoryType(MemoryType.EMOTION.getCode())
            .subject(subject)
            .content(content)
            .importance(0.6) // 情感记忆默认稍高
            .mentionedCount(0);
    }

    /**
     * 创建事件记忆的Builder辅助方法
     */
    public static MemoryBuilder eventMemory(Long aiPetId, String subject, String content) {
        return Memory.builder()
            .aiPetId(aiPetId)
            .memoryType(MemoryType.EVENT.getCode())
            .subject(subject)
            .content(content)
            .importance(0.7) // 事件记忆默认更高
            .mentionedCount(0);
    }
}
