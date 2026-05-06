package com.aicompanion.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 消息实体类
 *
 * 注意：这是PostgreSQL分区表，主键包含created_at作为分区键
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_message")
public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     * 注意：分区表主键是 (id, created_at) 组合键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 对话ID
     */
    @TableField("conversation_id")
    @NotNull(message = "对话ID不能为空")
    private Long conversationId;

    /**
     * 角色：1-用户 2-AI
     */
    @TableField("role")
    @NotNull(message = "角色不能为空")
    private Integer role;

    /**
     * 消息内容
     */
    @TableField("content")
    @NotBlank(message = "消息内容不能为空")
    private String content;

    /**
     * 情绪分数（-1到1）
     */
    @TableField("emotion_score")
    @DecimalMin(value = "-1.0", message = "情绪分数最小为-1")
    @DecimalMax(value = "1.0", message = "情绪分数最大为1")
    private BigDecimal emotionScore;

    /**
     * 情绪类型（happy/sad/angry等）
     */
    @TableField("emotion_type")
    @Size(max = 32, message = "情绪类型长度不能超过32")
    private String emotionType;

    /**
     * 客户端生成的唯一ID（幂等性）
     */
    @TableField("message_id")
    @Size(max = 64, message = "MessageID长度不能超过64")
    private String messageId;

    /**
     * 调用LLM时的完整提示词（仅role=2 AI消息，开发调试用）
     */
    @TableField("chat_prompt")
    private String chatPrompt;

    /**
     * 创建时间（分区键）
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 判断是否为用户消息
     */
    public boolean isFromUser() {
        return role != null && role == 1;
    }

    /**
     * 判断是否为AI消息
     */
    public boolean isFromAI() {
        return role != null && role == 2;
    }

    /**
     * 获取角色描述
     */
    public String getRoleDescription() {
        if (role == null) {
            return "未知";
        }
        return role == 1 ? "用户" : "AI";
    }

    /**
     * 获取情绪描述
     */
    public String getEmotionDescription() {
        if (emotionScore == null) {
            return "平静";
        }

        double score = emotionScore.doubleValue();
        if (score > 0.5) {
            return "非常积极";
        } else if (score > 0.2) {
            return "积极";
        } else if (score > -0.2) {
            return "平静";
        } else if (score > -0.5) {
            return "消极";
        } else {
            return "非常消极";
        }
    }

    /**
     * 角色常量
     */
    public static final int ROLE_USER = 1;
    public static final int ROLE_AI = 2;
}
