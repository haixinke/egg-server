package com.aicompanion.infrastructure.wechat;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 微信Web扫码登录响应
 *
 * @author AI Companion Team
 */
@Data
public class WeChatWebLoginResponse {

    /**
     * 接口调用凭证
     */
    @JsonProperty("access_token")
    private String accessToken;

    /**
     * access_token有效期（秒）
     */
    @JsonProperty("expires_in")
    private Integer expiresIn;

    /**
     * 用户刷新access_token
     */
    @JsonProperty("refresh_token")
    private String refreshToken;

    /**
     * 用户唯一标识
     */
    private String openid;

    /**
     * 用户授权的作用域
     */
    private String scope;

    /**
     * 用户在开放平台的唯一标识符
     */
    private String unionid;

    /**
     * 错误码
     */
    @JsonProperty("errcode")
    private Integer errorCode;

    /**
     * 错误信息
     */
    @JsonProperty("errmsg")
    private String errorMessage;

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return errorCode == null || errorCode == 0;
    }
}
