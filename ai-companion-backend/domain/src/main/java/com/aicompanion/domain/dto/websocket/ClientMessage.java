package com.aicompanion.domain.dto.websocket;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;

/**
 * WebSocket客户端消息协议
 * 客户端发送给服务端的消息基类
 *
 * @author AI Companion Team
 */
@Data
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ChatMessage.class, name = "message"),
        @JsonSubTypes.Type(value = PingMessage.class, name = "ping")
})
public abstract class ClientMessage {

    /**
     * 消息类型
     */
    protected String type;

    /**
     * 对话ID
     */
    protected Long conversationId;

    /**
     * 时间戳
     */
    protected Long timestamp;
}
