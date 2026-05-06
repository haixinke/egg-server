package com.aicompanion.domain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 创建AI宠物请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Schema(description = "创建AI宠物请求")
public class CreateAiPetRequest {

    @Schema(description = "AI的名字", required = true, example = "小智")
    @NotBlank(message = "AI名字不能为空")
    @Size(max = 64, message = "AI名字长度不能超过64")
    private String name;

    @Schema(description = "AI的出生时间（用于八字计算）", required = true, example = "2024-01-01T12:00:00")
    @NotNull(message = "出生时间不能为空")
    private LocalDateTime birthDatetime;

    @Schema(description = "是否自动计算八字", example = "true")
    private Boolean autoCalculateEightChar = true;
}
