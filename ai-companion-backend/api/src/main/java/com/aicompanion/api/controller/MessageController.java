package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.MessageService;
import com.aicompanion.domain.dto.request.SendMessageRequest;
import com.aicompanion.domain.dto.response.ChatPromptResponse;
import com.aicompanion.domain.dto.response.MessageResponse;
import com.aicompanion.domain.dto.response.SendMessageResponse;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息控制器
 *
 * 处理消息发送、消息历史查询等操作
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
@Validated
@Tag(name = "消息管理", description = "消息相关接口")
public class MessageController {

    private final MessageService messageService;
    private final JwtUtil jwtUtil;

    @PostMapping("/{id}/messages")
    @Operation(summary = "发送消息", description = "发送消息并获取AI回复")
    public ResponseEntity<ApiResponse<SendMessageResponse>> sendMessage(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {

        log.info("发送消息请求: conversationId={}, messageId={}, content={}",
                conversationId, request.getMessageId(), request.getContent());

        try {
            // 验证JWT并获取用户ID
            Long userId = getUserIdFromAuthHeader(authorization);

            // 设置conversationId到请求对象
            request.setConversationId(conversationId);

            // 发送消息并获取AI回复
            SendMessageResponse response = messageService.sendMessage(userId, request);
            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (BizException e) {
            log.error("发送消息失败: conversationId={}, error={}", conversationId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("发送消息异常: conversationId={}", conversationId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "获取消息历史", description = "获取对话的消息历史记录")
    public ResponseEntity<ApiResponse<List<MessageResponse>>> getMessageHistory(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "对话ID") @PathVariable("id") Long conversationId,
            @Parameter(description = "页码（从1开始）") @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "50") @Min(1) @Max(100) Integer size) {

        log.info("获取消息历史: conversationId={}, page={}, size={}", conversationId, page, size);

        try {
            // 验证JWT
            getUserIdFromAuthHeader(authorization);

            // 获取消息历史
            List<MessageResponse> messages = messageService.getMessageHistory(conversationId, size);
            return ResponseEntity.ok(ApiResponse.success(messages));

        } catch (BizException e) {
            log.error("获取消息历史失败: conversationId={}, error={}", conversationId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取消息历史异常: conversationId={}", conversationId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping("/{id}/messages/{messageId}/prompt")
    @Operation(summary = "获取AI消息的LLM提示词", description = "根据消息ID查询AI回复所使用的完整提示词，仅用于开发调试")
    public ResponseEntity<ApiResponse<ChatPromptResponse>> getChatPrompt(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "对话ID") @PathVariable("id") Long conversationId,
            @Parameter(description = "消息ID") @PathVariable("messageId") Long messageId) {

        log.info("获取AI消息提示词: conversationId={}, messageId={}", conversationId, messageId);

        try {
            // 验证JWT并获取用户ID
            Long userId = getUserIdFromAuthHeader(authorization);

            // 获取提示词
            ChatPromptResponse response = messageService.getChatPrompt(userId, conversationId, messageId);
            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (BizException e) {
            log.error("获取AI消息提示词失败: conversationId={}, messageId={}, error={}", conversationId, messageId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取AI消息提示词异常: conversationId={}, messageId={}", conversationId, messageId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    /**
     * 从 Authorization header 中提取用户ID
     *
     * @param authorization Authorization header值
     * @return 用户ID
     * @throws BizException 如果token无效或过期
     */
    private Long getUserIdFromAuthHeader(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new BizException(ErrorCode.TOKEN_MISSING);
        }

        // 移除 "Bearer " 前缀
        String token = authorization.startsWith("Bearer ")
                ? authorization.substring(7)
                : authorization;

        if (!jwtUtil.validateToken(token)) {
            throw new BizException(ErrorCode.TOKEN_INVALID);
        }

        return jwtUtil.getUserIdFromToken(token);
    }
}
