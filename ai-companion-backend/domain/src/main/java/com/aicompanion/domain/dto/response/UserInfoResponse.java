package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 用户信息响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户信息响应")
public class UserInfoResponse {

    @Schema(description = "用户ID", example = "1")
    private Long id;

    @Schema(description = "微信OpenID", example = "oxxxxxxx")
    private String wechatOpenid;

    @Schema(description = "用户昵称", example = "小明")
    private String nickname;

    @Schema(description = "用户头像URL", example = "https://example.com/avatar.jpg")
    private String avatarUrl;

    @Schema(description = "性别：0-未知 1-男 2-女", example = "1")
    private Integer gender;

    @Schema(description = "性别描述", example = "男")
    private String genderDescription;

    @Schema(description = "用户生日", example = "1990-01-01")
    private LocalDate birthDate;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private String createdAt;

    @Schema(description = "AI宠物ID（如果存在）", example = "1")
    private Long aiPetId;

    @Schema(description = "AI宠物名字", example = "小智")
    private String aiPetName;

    @Schema(description = "AI等级", example = "5")
    private Integer aiPetLevel;
}
