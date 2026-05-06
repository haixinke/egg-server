package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 情绪分析结果DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "情绪分析结果")
public class EmotionAnalysis {

    @Schema(description = "情绪类型：happy-开心, sad-难过, angry-生气, lonely-孤独, anxious-焦虑, grateful-感恩, confused-困惑, excited-兴奋, neutral-平静", example = "happy")
    private String emotionType;

    @Schema(description = "情绪分数（0-1）", example = "0.85")
    private Double emotionScore;

    @Schema(description = "分析置信度（0-1）", example = "0.9")
    @Builder.Default
    private Double confidence = 1.0; // 同时作为字段默认值，确保Jackson反序列化时也有值

    @Schema(description = "情绪分析原因说明", example = "用户提到失眠，语气低落")
    private String reason;

    @Schema(description = "分析器类型：keyword-关键词, llm-大模型", example = "llm")
    private String analyzerType;
}
