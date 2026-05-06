package com.aicompanion.domain.dto.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 错误消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ErrorMessage extends ServerMessage {

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    public ErrorMessage(String type, Long conversationId, String errorCode, String errorMessage) {
        super(type, conversationId);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    public static ErrorMessage of(Long conversationId, String errorCode, String errorMessage) {
        return new ErrorMessage("error", conversationId, errorCode, errorMessage);
    }
}
