package com.aicompanion.application.service.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 智谱AI Chat请求DTO
 *
 * 对应智谱AI Chat API的请求格式
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    /**
     * 模型名称（如：glm-4, glm-4.5-air）
     */
    private String model;

    /**
     * 消息列表
     */
    private List<ChatMessage> messages;

    /**
     * 温度参数（0-1），控制随机性
     */
    @Builder.Default
    private Double temperature = 0.7;

    /**
     * Top-p采样
     */
    @Builder.Default
    private Double top_p = 0.9;

    /**
     * 最大token数
     */
    @Builder.Default
    private Integer max_tokens = 1024;

    /**
     * 是否流式输出
     */
    @Builder.Default
    private Boolean stream = false;
}
