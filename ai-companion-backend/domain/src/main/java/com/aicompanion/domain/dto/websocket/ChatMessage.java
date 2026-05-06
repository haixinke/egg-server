package com.aicompanion.domain.dto.websocket;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天消息
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ChatMessage extends ClientMessage {
    /**
     * 消息内容
     */
    private String content;

    /**
     * 客户端生成的唯一消息ID（用于幂等性）
     */
    private String messageId;

    public ChatMessage() {
        this.type = "message";
    }
}
