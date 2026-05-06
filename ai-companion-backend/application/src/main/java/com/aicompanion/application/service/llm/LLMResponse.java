package com.aicompanion.application.service.llm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * LLM响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LLMResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 响应内容
     */
    private String content;

    /**
     * 使用的模型
     */
    private String model;

    /**
     * Token使用情况
     */
    private Usage usage;

    /**
     * 结束原因
     */
    private String finishReason;

    /**
     * Token使用统计
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Usage implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 输入token数
         */
        private Integer promptTokens;

        /**
         * 输出token数
         */
        private Integer completionTokens;

        /**
         * 总token数
         */
        private Integer totalTokens;
    }
}
