package com.aicompanion.domain.enums;

import lombok.Getter;

/**
 * 业务错误码枚举
 *
 * @author AI Companion Team
 */
@Getter
public enum ErrorCode {

    // ================================
    // 通用错误 1xxx
    // ================================
    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务暂时不可用"),

    // ================================
    // 用户错误 10xxx
    // ================================
    USER_NOT_FOUND(10001, "用户不存在"),
    USER_ALREADY_EXISTS(10002, "用户已存在"),
    USER_DISABLED(10003, "用户已被禁用"),
    USER_PROFILE_INCOMPLETE(10004, "用户资料不完整"),

    // ================================
    // AI宠物错误 11xxx
    // ================================
    AI_PET_NOT_FOUND(11001, "AI宠物不存在"),
    AI_PET_ALREADY_EXISTS(11002, "AI宠物已存在"),
    AI_PET_LIMIT_EXCEEDED(11003, "AI宠物数量已达上限"),
    AI_PET_BIRTH_DATE_INVALID(11004, "AI宠物出生日期无效"),

    // ================================
    // 对话错误 12xxx
    // ================================
    CONVERSATION_NOT_FOUND(12001, "对话不存在"),
    CONVERSATION_ACCESS_DENIED(12002, "无权访问此对话"),
    MESSAGE_NOT_FOUND(12003, "消息不存在"),
    MESSAGE_EMPTY(12004, "消息内容不能为空"),

    // ================================
    // 记忆错误 13xxx
    // ================================
    MEMORY_NOT_FOUND(13001, "记忆不存在"),
    MEMORY_EXTRACTION_FAILED(13002, "记忆提取失败"),
    MEMORY_STORAGE_FAILED(13003, "记忆存储失败"),
    MEMORY_SEARCH_FAILED(13004, "记忆检索失败"),
    MEMORY_EMBEDDING_FAILED(13005, "向量嵌入生成失败"),
    MEMORY_INVALID_TYPE(13006, "无效的记忆类型"),
    MEMORY_INVALID_IMPORTANCE(13007, "重要性分数超出范围"),
    MEMORY_RELATION_NOT_FOUND(13008, "记忆关联不存在"),
    MEMORY_RELATION_CREATE_FAILED(13009, "记忆关联创建失败"),

    // ================================
    // LLM错误 14xxx
    // ================================
    LLM_SERVICE_ERROR(14001, "AI服务暂时不可用"),
    LLM_QUOTA_EXCEEDED(14002, "使用配额已用尽"),
    LLM_RESPONSE_EMPTY(14003, "AI响应为空"),
    LLM_TIMEOUT(14004, "AI服务超时"),
    LLM_RATE_LIMIT_EXCEEDED(14005, "AI服务调用频率超限"),

    // ================================
    // 认证授权错误 15xxx
    // ================================
    TOKEN_INVALID(15001, "Token无效"),
    TOKEN_EXPIRED(15002, "Token已过期"),
    TOKEN_MISSING(15003, "Token缺失"),
    WECHAT_LOGIN_FAILED(15004, "微信登录失败"),
    WECHAT_CODE_INVALID(15005, "微信授权码无效"),
    INVALID_CREDENTIALS(15006, "用户名或密码错误"),  // ✅ Web登录失败

    // ================================
    // 内容审核错误 16xxx
    // ================================
    CONTENT_VIOLATION(16001, "内容违规"),
    CONTENT_SENSITIVE(16002, "内容包含敏感信息"),
    CONTENT_SPAM(16003, "内容涉嫌垃圾信息"),

    // ================================
    // 知识库错误 17xxx
    // ================================
    KNOWLEDGE_RETRIEVAL_FAILED(17001, "知识检索失败"),
    KNOWLEDGE_NOT_FOUND(17002, "知识不存在"),
    KNOWLEDGE_EMBEDDING_FAILED(17003, "知识向量生成失败"),
    KNOWLEDGE_INIT_FAILED(17004, "知识库初始化失败");

    /**
     * 错误码
     */
    private final int code;

    /**
     * 错误消息
     */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * 根据code获取ErrorCode
     *
     * @param code 错误码
     * @return ErrorCode，如果不存在返回null
     */
    public static ErrorCode valueOf(int code) {
        for (ErrorCode errorCode : values()) {
            if (errorCode.getCode() == code) {
                return errorCode;
            }
        }
        return null;
    }
}
