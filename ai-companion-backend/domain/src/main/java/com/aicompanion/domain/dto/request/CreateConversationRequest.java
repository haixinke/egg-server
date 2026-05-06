package com.aicompanion.domain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建对话请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Schema(description = "创建对话请求")
public class CreateConversationRequest {

    @Schema(description = "AI宠物ID", required = true, example = "1")
    @NotNull(message = "AI宠物ID不能为空")
    private Long aiPetId;

    @Schema(description = "对话标题（可选，为空时自动生成）", example = "关于未来的对话")
    @Size(max = 256, message = "标题长度不能超过256")
    private String title;
}
