package com.aicompanion.application.service.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 智谱AI Chat响应DTO
 *
 * 对应智谱AI Chat API的响应格式
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    /**
     * 响应ID
     */
    private String id;

    /**
     * 对象类型（通常是 chat.completion）
     */
    private String object;

    /**
     * 创建时间戳
     */
    private Long created;

    /**
     * 使用的模型
     */
    private String model;

    /**
     * 选择项列表
     */
    private List<ChatChoice> choices;

    /**
     * Token使用统计
     */
    private ChatUsage usage;

    /**
     * 错误信息（如果有）
     */
    private ErrorInfo error;

    /**
     * 错误信息DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorInfo {
        private String code;
        private String message;
        private String type;
    }
}
