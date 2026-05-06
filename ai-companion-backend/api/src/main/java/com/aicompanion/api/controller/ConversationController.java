package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.ConversationService;
import com.aicompanion.domain.dto.request.CreateConversationRequest;
import com.aicompanion.domain.dto.response.ConversationDetailResponse;
import com.aicompanion.domain.dto.response.ConversationResponse;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 对话控制器
 *
 * 处理对话的创建、查询、更新、删除等操作
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
@Validated
@Tag(name = "对话管理", description = "对话相关接口")
public class ConversationController {

    private final ConversationService conversationService;
    private final JwtUtil jwtUtil;

    @PostMapping
    @Operation(summary = "创建对话", description = "创建新的对话")
    public ResponseEntity<ApiResponse<ConversationResponse>> createConversation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody CreateConversationRequest request) {

        log.info("创建对话请求: aiPetId={}, title={}", request.getAiPetId(), request.getTitle());

        try {
            // 验证JWT并获取用户ID
            Long userId = getUserIdFromAuthHeader(authorization);

            // 创建对话
            ConversationResponse response = conversationService.createConversation(userId, request);
            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (BizException e) {
            log.error("创建对话失败: aiPetId={}, error={}", request.getAiPetId(), e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("创建对话异常: aiPetId={}", request.getAiPetId(), e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping
    @Operation(summary = "获取对话列表", description = "分页获取用户的对话列表")
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> getConversationList(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "页码（从1开始）") @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size) {

        log.info("获取对话列表: page={}, size={}", page, size);

        try {
            // 验证JWT并获取用户ID
            Long userId = getUserIdFromAuthHeader(authorization);

            // 获取对话列表
            List<ConversationResponse> conversations = conversationService.getConversationList(userId, page, size);
            return ResponseEntity.ok(ApiResponse.success(conversations));

        } catch (BizException e) {
            log.error("获取对话列表失败: error={}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取对话列表异常", e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取对话详情", description = "根据ID获取对话详细信息")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> getConversationDetail(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "对话ID") @PathVariable("id") Long conversationId) {

        log.info("获取对话详情: conversationId={}", conversationId);

        try {
            // 验证JWT
            getUserIdFromAuthHeader(authorization);

            // 获取对话详情
            ConversationDetailResponse response = conversationService.getConversationDetail(conversationId);
            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (BizException e) {
            log.error("获取对话详情失败: conversationId={}, error={}", conversationId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取对话详情异常: conversationId={}", conversationId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @PutMapping("/{id}/title")
    @Operation(summary = "更新对话标题", description = "更新对话的标题")
    public ResponseEntity<ApiResponse<Void>> updateConversationTitle(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "对话ID") @PathVariable("id") Long conversationId,
            @Valid @RequestBody UpdateTitleRequest request) {

        log.info("更新对话标题: conversationId={}, title={}", conversationId, request.getTitle());

        try {
            // 验证JWT
            getUserIdFromAuthHeader(authorization);

            // 更新标题
            conversationService.updateConversationTitle(conversationId, request.getTitle());
            return ResponseEntity.ok(ApiResponse.success());

        } catch (BizException e) {
            log.error("更新对话标题失败: conversationId={}, error={}", conversationId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("更新对话标题异常: conversationId={}", conversationId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除对话", description = "删除指定的对话")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "对话ID") @PathVariable("id") Long conversationId) {

        log.info("删除对话: conversationId={}", conversationId);

        try {
            // 验证JWT
            getUserIdFromAuthHeader(authorization);

            // 删除对话
            conversationService.deleteConversation(conversationId);
            return ResponseEntity.ok(ApiResponse.success());

        } catch (BizException e) {
            log.error("删除对话失败: conversationId={}, error={}", conversationId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("删除对话异常: conversationId={}", conversationId, e);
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

    /**
     * 更新标题请求DTO
     */
    @Data
    public static class UpdateTitleRequest {

        @NotBlank(message = "标题不能为空")
        @Size(max = 256, message = "标题长度不能超过256")
        private String title;
    }
}
