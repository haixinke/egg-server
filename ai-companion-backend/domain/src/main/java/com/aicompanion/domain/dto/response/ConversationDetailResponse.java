package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 对话详情响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "对话详情响应")
public class ConversationDetailResponse {

    @Schema(description = "对话ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "AI宠物ID", example = "1")
    private Long aiPetId;

    @Schema(description = "对话标题", example = "关于未来的对话")
    private String title;

    @Schema(description = "消息数量", example = "10")
    private Integer messageCount;

    @Schema(description = "最后一条消息时间", example = "2024-01-01T12:00:00")
    private LocalDateTime lastMessageAt;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间", example = "2024-01-01T12:00:00")
    private LocalDateTime updatedAt;
}
