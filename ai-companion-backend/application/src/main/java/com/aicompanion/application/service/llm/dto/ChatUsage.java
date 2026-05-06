package com.aicompanion.application.service.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智谱AI Chat Token使用统计DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatUsage {

    /**
     * 输入token数
     */
    private Integer prompt_tokens;

    /**
     * 输出token数
     */
    private Integer completion_tokens;

    /**
     * 总token数
     */
    private Integer total_tokens;
}
