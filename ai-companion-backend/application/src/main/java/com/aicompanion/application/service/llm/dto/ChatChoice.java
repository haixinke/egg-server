package com.aicompanion.application.service.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智谱AI Chat选择项DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatChoice {

    /**
     * 索引（通常为0）
     */
    private Integer index;

    /**
     * 消息响应
     */
    private ChatMessageResponse message;

    /**
     * 结束原因（stop, length, content_filter等）
     */
    private String finish_reason;
}
