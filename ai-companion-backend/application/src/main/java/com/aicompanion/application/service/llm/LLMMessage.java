package com.aicompanion.application.service.llm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * LLM消息DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LLMMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 角色：system, user, assistant
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 创建系统消息
     */
    public static LLMMessage system(String content) {
        return LLMMessage.builder()
                .role("system")
                .content(content)
                .build();
    }

    /**
     * 创建用户消息
     */
    public static LLMMessage user(String content) {
        return LLMMessage.builder()
                .role("user")
                .content(content)
                .build();
    }

    /**
     * 创建助手消息
     */
    public static LLMMessage assistant(String content) {
        return LLMMessage.builder()
                .role("assistant")
                .content(content)
                .build();
    }
}
