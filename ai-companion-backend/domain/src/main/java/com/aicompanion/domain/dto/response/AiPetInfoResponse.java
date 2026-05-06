package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * AI宠物信息响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI宠物信息响应")
public class AiPetInfoResponse {

    @Schema(description = "AI宠物ID", example = "1")
    private Long id;

    @Schema(description = "AI的名字", example = "小智")
    private String name;

    @Schema(description = "AI的出生时间", example = "2024-01-01T12:00:00")
    private LocalDateTime birthDatetime;

    @Schema(description = "八字（年月日时四柱）", example = "甲子 乙丑 丙寅 丁卯")
    private String eightChar;

    @Schema(description = "主五行属性", example = "木")
    private String mainElement;

    @Schema(description = "五行属性描述", example = "木主仁，性格温和善良")
    private String mainElementDescription;

    @Schema(description = "西方星座", example = "ARIES")
    private String zodiacSign;

    @Schema(description = "星座中文名", example = "白羊座")
    private String zodiacSignName;

    @Schema(description = "星座描述", example = "充满活力和冒险精神...")
    private String zodiacSignDescription;

    @Schema(description = "性格参数")
    private Personality personality;

    @Schema(description = "成长等级", example = "5")
    private Integer level;

    @Schema(description = "成长经验值", example = "350")
    private Integer experience;

    @Schema(description = "下一级所需经验值", example = "450")
    private Integer nextLevelExperience;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private String createdAt;

    /**
     * 性格参数内部类
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "性格参数")
    public static class Personality {

        @Schema(description = "理性值（0-1）", example = "0.7")
        private Double rationality;

        @Schema(description = "共情值（0-1）", example = "0.8")
        private Double empathy;

        @Schema(description = "幽默值（0-1）", example = "0.6")
        private Double humor;
    }

    /**
     * 五行属性描述（支持英文和中文输入）
     */
    public static String getElementDescription(String element) {
        if (element == null) {
            return "未知";
        }
        return switch (element) {
            case "metal", "金" -> "金主义，性格坚毅果断";
            case "wood", "木" -> "木主仁，性格温和善良";
            case "water", "水" -> "水主智，性格聪明灵活";
            case "fire", "火" -> "火主礼，性格热情开朗";
            case "earth", "土" -> "土主信，性格稳重踏实";
            default -> "未知";
        };
    }
}
