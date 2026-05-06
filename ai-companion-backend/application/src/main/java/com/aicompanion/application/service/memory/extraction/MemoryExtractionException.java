package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;

/**
 * 记忆提取异常
 *
 * 当记忆提取失败时抛出
 *
 * @author AI Companion Team
 */
public class MemoryExtractionException extends BizException {

    public MemoryExtractionException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public MemoryExtractionException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message + ": " + cause.getMessage());
        this.initCause(cause);
    }

    public static MemoryExtractionException extractionFailed(String message) {
        return new MemoryExtractionException(ErrorCode.MEMORY_EXTRACTION_FAILED, message);
    }

    public static MemoryExtractionException extractionFailed(String message, Throwable cause) {
        return new MemoryExtractionException(ErrorCode.MEMORY_EXTRACTION_FAILED, message, cause);
    }

    public static MemoryExtractionException llmError(String message) {
        return new MemoryExtractionException(ErrorCode.LLM_SERVICE_ERROR, message);
    }

    public static MemoryExtractionException llmError(String message, Throwable cause) {
        return new MemoryExtractionException(ErrorCode.LLM_SERVICE_ERROR, message, cause);
    }

    public static MemoryExtractionException invalidInput(String message) {
        return new MemoryExtractionException(ErrorCode.BAD_REQUEST, message);
    }
}
