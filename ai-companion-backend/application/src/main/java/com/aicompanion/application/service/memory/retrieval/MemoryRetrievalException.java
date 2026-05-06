package com.aicompanion.application.service.memory.retrieval;

import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;

/**
 * 记忆检索异常
 *
 * 当记忆检索失败时抛出
 *
 * @author AI Companion Team
 */
public class MemoryRetrievalException extends BizException {

    public MemoryRetrievalException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public MemoryRetrievalException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message + ": " + cause.getMessage());
        this.initCause(cause);
    }

    public static MemoryRetrievalException searchFailed(String message) {
        return new MemoryRetrievalException(ErrorCode.MEMORY_SEARCH_FAILED, message);
    }

    public static MemoryRetrievalException searchFailed(String message, Throwable cause) {
        return new MemoryRetrievalException(ErrorCode.MEMORY_SEARCH_FAILED, message, cause);
    }

    public static MemoryRetrievalException embeddingFailed(String message) {
        return new MemoryRetrievalException(ErrorCode.MEMORY_EMBEDDING_FAILED, message);
    }

    public static MemoryRetrievalException invalidQuery(String message) {
        return new MemoryRetrievalException(ErrorCode.BAD_REQUEST, message);
    }
}
