package com.aicompanion.domain.dto.websocket;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * WebSocket服务端消息协议
 * 服务端发送给客户端的消息基类
 *
 * @author AI Companion Team
 */
@Data
@NoArgsConstructor
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = AiTokenMessage.class, name = "ai_token"),
        @JsonSubTypes.Type(value = AiCompleteMessage.class, name = "ai_complete"),
        @JsonSubTypes.Type(value = ErrorMessage.class, name = "error"),
        @JsonSubTypes.Type(value = PongMessage.class, name = "pong")
})
public abstract class ServerMessage {

    /**
     * 消息类型
     */
    protected String type;

    /**
     * 对话ID
     */
    protected Long conversationId;

    protected ServerMessage(String type, Long conversationId) {
        this.type = type;
        this.conversationId = conversationId;
    }
}
