package com.aicompanion.domain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送消息请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Schema(description = "发送消息请求")
public class SendMessageRequest {

    @Schema(description = "对话ID（由Controller从路径参数设置）", example = "1")
    private Long conversationId;

    @Schema(description = "消息内容", required = true, example = "你好，今天天气怎么样？")
    @NotBlank(message = "消息内容不能为空")
    @Size(max = 5000, message = "消息内容长度不能超过5000")
    private String content;

    @Schema(description = "客户端生成的唯一消息ID（幂等性）", required = true, example = "msg_uuid_12345")
    @NotBlank(message = "消息ID不能为空")
    @Size(max = 64, message = "消息ID长度不能超过64")
    private String messageId;
}
