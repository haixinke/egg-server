package com.aicompanion.domain.dto.websocket;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 心跳消息
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class PingMessage extends ClientMessage {

    public PingMessage() {
        this.type = "ping";
    }
}
