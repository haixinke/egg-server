package com.aicompanion.domain.exception;

import com.aicompanion.domain.enums.ErrorCode;
import lombok.Getter;

/**
 * 业务异常类
 *
 * @author AI Companion Team
 */
@Getter
public class BizException extends RuntimeException {

    /**
     * 错误码
     */
    private final int code;

    /**
     * 构造函数（使用错误码枚举）
     *
     * @param errorCode 错误码枚举
     */
    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * 构造函数（使用错误码枚举+自定义消息）
     *
     * @param errorCode 错误码枚举
     * @param message   自定义消息
     */
    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * 构造函数（自定义码和消息）
     *
     * @param code    错误码
     * @param message 错误消息
     */
    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 构造函数（使用错误码枚举+带参数的消息）
     *
     * @param errorCode 错误码枚举
     * @param message   带参数的消息（使用String.format）
     * @param args      格式化参数
     */
    public BizException(ErrorCode errorCode, String message, Object... args) {
        super(String.format(message, args));
        this.code = errorCode.getCode();
    }

    /**
     * 构造函数（使用错误码枚举+异常原因）
     *
     * @param errorCode 错误码枚举
     * @param cause     异常原因
     */
    public BizException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.code = errorCode.getCode();
    }

    /**
     * 静态工厂方法：快速创建业务异常
     *
     * @param errorCode 错误码枚举
     * @return BizException
     */
    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    /**
     * 静态工厂方法：快速创建带自定义消息的业务异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义消息
     * @return BizException
     */
    public static BizException of(ErrorCode errorCode, String message) {
        return new BizException(errorCode, message);
    }
}
