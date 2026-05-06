package com.aicompanion.infrastructure.wechat;

import lombok.Getter;

/**
 * 微信API异常
 *
 * @author AI Companion Team
 */
@Getter
public class WeChatApiException extends RuntimeException {

    private final Integer errorCode;

    public WeChatApiException(Integer errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public WeChatApiException(String message) {
        this(null, message);
    }
}
