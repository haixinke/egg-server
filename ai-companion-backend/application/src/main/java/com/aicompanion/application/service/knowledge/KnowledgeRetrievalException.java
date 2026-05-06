package com.aicompanion.application.service.knowledge;

/**
 * 知识检索异常
 *
 * 当知识检索操作失败时抛出
 *
 * @author AI Companion Team
 */
public class KnowledgeRetrievalException extends RuntimeException {

    public KnowledgeRetrievalException(String message) {
        super(message);
    }

    public KnowledgeRetrievalException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * 创建搜索失败异常
     */
    public static KnowledgeRetrievalException searchFailed(String message, Throwable cause) {
        return new KnowledgeRetrievalException("知识搜索失败: " + message, cause);
    }

    /**
     * 创建无效参数异常
     */
    public static KnowledgeRetrievalException invalidParameter(String message) {
        return new KnowledgeRetrievalException("无效参数: " + message);
    }
}
