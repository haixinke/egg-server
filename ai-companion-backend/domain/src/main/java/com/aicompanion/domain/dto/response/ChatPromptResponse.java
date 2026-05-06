package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI消息提示词响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI消息提示词响应")
public class ChatPromptResponse {

    @Schema(description = "消息ID", example = "1001")
    private Long messageId;

    @Schema(description = "AI回复内容摘要（前50字）", example = "你好！很高兴见到你...")
    private String contentPreview;

    @Schema(description = "调用LLM的完整提示词", example = "【系统提示词】\n你是一个温暖幽默的AI朋友...\n\n【用户消息】\n你好")
    private String chatPrompt;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;

    /**
     * 从Message实体转换为ChatPromptResponse
     */
    public static ChatPromptResponse from(com.aicompanion.domain.entity.Message message) {
        String content = message.getContent();
        String preview = content != null && content.length() > 50
                ? content.substring(0, 50) + "..."
                : content;

        return ChatPromptResponse.builder()
                .messageId(message.getId())
                .contentPreview(preview)
                .chatPrompt(message.getChatPrompt())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
