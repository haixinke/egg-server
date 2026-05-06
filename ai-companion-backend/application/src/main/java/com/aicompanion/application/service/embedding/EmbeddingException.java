package com.aicompanion.application.service.embedding;

import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;

/**
 * 向量嵌入异常
 *
 * 当向量嵌入生成失败时抛出
 *
 * @author AI Companion Team
 */
public class EmbeddingException extends BizException {

    public EmbeddingException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    /**
     * 构造函数（带异常原因）
     * 注意：将异常原因信息附加到消息中
     *
     * @param errorCode 错误码
     * @param message   错误消息
     * @param cause     异常原因
     */
    public EmbeddingException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message + ": " + cause.getMessage());
        this.initCause(cause);
    }

    public static EmbeddingException apiError(String message) {
        return new EmbeddingException(ErrorCode.MEMORY_EMBEDDING_FAILED, message);
    }

    public static EmbeddingException apiError(String message, Throwable cause) {
        return new EmbeddingException(ErrorCode.MEMORY_EMBEDDING_FAILED, message, cause);
    }

    public static EmbeddingException networkError(String message) {
        return new EmbeddingException(ErrorCode.LLM_SERVICE_ERROR, message);
    }

    public static EmbeddingException networkError(String message, Throwable cause) {
        return new EmbeddingException(ErrorCode.LLM_SERVICE_ERROR, message, cause);
    }

    public static EmbeddingException timeoutError(String message) {
        return new EmbeddingException(ErrorCode.LLM_TIMEOUT, message);
    }

    public static EmbeddingException rateLimitError(String message) {
        return new EmbeddingException(ErrorCode.LLM_RATE_LIMIT_EXCEEDED, message);
    }

    public static EmbeddingException invalidResponse(String message) {
        return new EmbeddingException(ErrorCode.LLM_RESPONSE_EMPTY, message);
    }
}
