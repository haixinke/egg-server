package com.aicompanion.domain.dto.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 心跳响应消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class PongMessage extends ServerMessage {

    /**
     * 服务器时间戳
     */
    private Long serverTimestamp;

    public PongMessage(String type, Long conversationId, Long serverTimestamp) {
        super(type, conversationId);
        this.serverTimestamp = serverTimestamp;
    }

    public static PongMessage create() {
        return new PongMessage("pong", null, System.currentTimeMillis());
    }
}
