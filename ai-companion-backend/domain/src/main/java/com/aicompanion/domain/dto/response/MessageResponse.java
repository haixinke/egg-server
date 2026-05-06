package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 消息响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "消息响应")
public class MessageResponse {

    @Schema(description = "消息ID", example = "1")
    private Long id;

    @Schema(description = "对话ID", example = "1")
    private Long conversationId;

    @Schema(description = "角色：1-用户 2-AI", example = "1")
    private Integer role;

    @Schema(description = "消息内容", example = "你好")
    private String content;

    @Schema(description = "情绪分数（-1到1）", example = "0.5")
    private BigDecimal emotionScore;

    @Schema(description = "情绪类型", example = "happy")
    private String emotionType;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "调用LLM的完整提示词（仅AI消息，开发调试用，生产环境为null）", example = "【系统提示词】\n...")
    private String chatPrompt;

    /**
     * 从Message实体转换为Response DTO
     */
    public static MessageResponse from(com.aicompanion.domain.entity.Message message) {
        return MessageResponse.builder()
                .id(message.getId())
                .conversationId(message.getConversationId())
                .role(message.getRole())
                .content(message.getContent())
                .emotionScore(message.getEmotionScore())
                .emotionType(message.getEmotionType())
                .chatPrompt(message.getChatPrompt())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
