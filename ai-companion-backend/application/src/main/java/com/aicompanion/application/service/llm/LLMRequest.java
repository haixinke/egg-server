package com.aicompanion.application.service.llm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * LLM请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LLMRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 模型名称
     */
    private String model;

    /**
     * 消息列表
     */
    private List<LLMMessage> messages;

    /**
     * 温度参数（0-1），控制随机性
     */
    @Builder.Default
    private Double temperature = 0.7;

    /**
     * 最大token数
     */
    @Builder.Default
    private Integer maxTokens = 1000;

    /**
     * Top-p采样
     */
    @Builder.Default
    private Double topP = 0.9;

    /**
     * 流式输出
     */
    @Builder.Default
    private Boolean stream = false;
}
