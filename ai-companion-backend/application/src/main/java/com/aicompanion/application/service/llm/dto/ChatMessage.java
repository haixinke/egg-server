package com.aicompanion.application.service.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智谱AI Chat消息DTO
 *
 * 对应智谱AI Chat API的消息格式
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    /**
     * 角色：system, user, assistant
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;
}
