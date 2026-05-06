package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 情绪适配结果DTO
 *
 * 记录根据用户情绪调整后的AI性格参数
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "情绪适配结果")
public class EmotionAdjustmentResult {

    @Schema(description = "用户情绪类型", example = "sad")
    private String userEmotionType;

    @Schema(description = "用户情绪分数（0-1）", example = "0.8")
    private Double userEmotionScore;

    @Schema(description = "调整后的理性度（0-1）", example = "0.35")
    private Double adjustedRationality;

    @Schema(description = "调整后的共情度（0-1）", example = "0.95")
    private Double adjustedEmpathy;

    @Schema(description = "调整后的幽默度（0-1）", example = "0.4")
    private Double adjustedHumor;

    @Schema(description = "调整说明", example = "检测到用户难过，提升共情度，降低理性度")
    private String adjustmentReason;
}
