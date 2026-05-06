package com.aicompanion.infrastructure.wechat;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 微信小程序Code换取Session响应
 *
 * @author AI Companion Team
 */
@Data
public class WeChatSessionResponse {

    /**
     * 用户唯一标识
     */
    private String openid;

    /**
     * 会话密钥
     */
    private String sessionKey;

    /**
     * 用户在开放平台的唯一标识符（满足UnionID下发条件时返回）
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
