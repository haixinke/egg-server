package com.aicompanion.domain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 微信小程序登录请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Schema(description = "微信小程序登录请求")
public class WechatMiniLoginRequest {

    @Schema(description = "微信小程序登录code", required = true, example = "071abc2w3def45")
    @NotBlank(message = "登录code不能为空")
    private String code;

    @Schema(description = "微信UnionID（可选，开放平台账号下唯一）", example = "oxxxxxxx")
    private String unionid;

    @Schema(description = "用户昵称（可选）", example = "小明")
    private String nickname;

    @Schema(description = "用户头像URL（可选）", example = "https://example.com/avatar.jpg")
    private String avatarUrl;

    @Schema(description = "性别：0-未知 1-男 2-女", example = "1")
    private Integer gender;
}
