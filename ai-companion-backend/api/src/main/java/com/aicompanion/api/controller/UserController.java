package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.dto.request.UpdateUserRequest;
import com.aicompanion.domain.dto.response.UserInfoResponse;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.exception.BizException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 *
 * 处理用户信息查询、更新等操作
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户信息相关接口")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "获取用户信息", description = "获取当前登录用户的详细信息")
    public ResponseEntity<ApiResponse<UserInfoResponse>> getUserInfo(
            @RequestHeader(value = "X-User-Id") Long userId) {
        log.info("获取用户信息请求: userId={}", userId);

        try {
            UserInfoResponse userInfo = userService.getUserInfo(userId);
            return ResponseEntity.ok(ApiResponse.success(userInfo));
        } catch (BizException e) {
            log.error("获取用户信息失败: userId={}, error={}", userId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取用户信息异常: userId={}", userId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PutMapping("/me")
    @Operation(summary = "更新用户信息", description = "更新当前登录用户的信息")
    public ResponseEntity<ApiResponse<UserInfoResponse>> updateUserInfo(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Valid @RequestBody UpdateUserRequest request) {
        log.info("更新用户信息请求: userId={}", userId);

        try {
            User updateData = User.builder()
                    .nickname(request.getNickname())
                    .avatarUrl(request.getAvatarUrl())
                    .gender(request.getGender())
                    .birthDate(request.getBirthDate())
                    .build();

            User updated = userService.updateUser(userId, updateData);
            UserInfoResponse response = userService.getUserInfo(updated.getId());

            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (BizException e) {
            log.error("更新用户信息失败: userId={}, error={}", userId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("更新用户信息异常: userId={}", userId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }
}
