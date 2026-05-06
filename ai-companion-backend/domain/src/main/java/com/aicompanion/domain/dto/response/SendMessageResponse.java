package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 发送消息响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "发送消息响应")
public class SendMessageResponse {

    @Schema(description = "用户消息ID", example = "1")
    private Long userMessageId;

    @Schema(description = "AI消息ID", example = "2")
    private Long aiMessageId;

    @Schema(description = "AI回复内容", example = "你好！今天天气晴朗，温度适宜...")
    private String aiContent;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;
}
