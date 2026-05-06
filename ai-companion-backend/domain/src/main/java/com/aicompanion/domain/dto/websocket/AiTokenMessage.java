package com.aicompanion.domain.dto.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * AI流式回复token消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class AiTokenMessage extends ServerMessage {

    /**
     * 消息ID
     */
    private Long messageId;

    /**
     * AI回复的token
     */
    private String token;

    /**
     * 是否为最后一个token
     */
    private Boolean isEnd;

    public AiTokenMessage(String type, Long conversationId, Long messageId, String token, Boolean isEnd) {
        super(type, conversationId);
        this.messageId = messageId;
        this.token = token;
        this.isEnd = isEnd;
    }

    public static AiTokenMessage of(Long conversationId, Long messageId, String token, boolean isEnd) {
        return new AiTokenMessage("ai_token", conversationId, messageId, token, isEnd);
    }
}
