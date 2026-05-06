package com.aicompanion.application.service.llm;

/**
 * LLM调用异常
 *
 * 用于封装大语言模型调用过程中的各种错误
 *
 * @author AI Companion Team
 */
public class LLMException extends RuntimeException {

    private final ErrorCode errorCode;

    public enum ErrorCode {
        API_UNAVAILABLE,      // API服务不可用
        API_ERROR,            // API调用错误
        AUTH_FAILED,          // 鉴权失败
        RATE_LIMIT_EXCEEDED,  // 调用频率超限
        NETWORK_ERROR,        // 网络错误
        INVALID_RESPONSE,     // 无效响应
        INSUFFICIENT_QUOTA    // 配额不足
    }

    public LLMException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public LLMException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    // 工厂方法
    public static LLMException apiUnavailable(String message) {
        return new LLMException(ErrorCode.API_UNAVAILABLE, message);
    }

    public static LLMException apiError(String message) {
        return new LLMException(ErrorCode.API_ERROR, message);
    }

    public static LLMException apiError(String message, Throwable cause) {
        return new LLMException(ErrorCode.API_ERROR, message, cause);
    }

    public static LLMException authFailed(String message) {
        return new LLMException(ErrorCode.AUTH_FAILED, message);
    }

    public static LLMException rateLimitExceeded(String message) {
        return new LLMException(ErrorCode.RATE_LIMIT_EXCEEDED, message);
    }

    public static LLMException networkError(String message) {
        return new LLMException(ErrorCode.NETWORK_ERROR, message);
    }

    public static LLMException networkError(String message, Throwable cause) {
        return new LLMException(ErrorCode.NETWORK_ERROR, message, cause);
    }

    public static LLMException invalidResponse(String message) {
        return new LLMException(ErrorCode.INVALID_RESPONSE, message);
    }

    public static LLMException insufficientQuota(String message) {
        return new LLMException(ErrorCode.INSUFFICIENT_QUOTA, message);
    }
}
