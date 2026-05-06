package com.aicompanion.domain.dto.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * AI回复完成消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class AiCompleteMessage extends ServerMessage {

    /**
     * 用户消息ID
     */
    private Long userMessageId;

    /**
     * AI消息ID
     */
    private Long aiMessageId;

    /**
     * 完整的AI回复内容
     */
    private String fullContent;

    public AiCompleteMessage(String type, Long conversationId, Long userMessageId, Long aiMessageId, String fullContent) {
        super(type, conversationId);
        this.userMessageId = userMessageId;
        this.aiMessageId = aiMessageId;
        this.fullContent = fullContent;
    }

    public static AiCompleteMessage of(Long conversationId, Long userMessageId, Long aiMessageId, String fullContent) {
        return new AiCompleteMessage("ai_complete", conversationId, userMessageId, aiMessageId, fullContent);
    }
}
