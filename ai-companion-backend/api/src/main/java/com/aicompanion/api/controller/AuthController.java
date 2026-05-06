package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.dto.request.RegisterRequest;
import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.request.WebLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 *
 * 处理用户登录、登出、Token刷新等认证相关操作
 * 统一使用Authorization: Bearer Token方式认证
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "用户认证相关接口")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/wx-mini-login")
    @Operation(summary = "微信小程序登录", description = "使用微信小程序code进行登录")
    public ResponseEntity<ApiResponse<LoginResponse>> wechatMiniLogin(
            @Valid @RequestBody WechatMiniLoginRequest request) {
        log.info("微信小程序登录请求: code={}", request.getCode());

        try {
            LoginResponse loginResponse = userService.loginByMiniProgram(request);
            return ResponseEntity.ok(ApiResponse.success(loginResponse));
        } catch (BizException e) {
            log.error("微信登录失败: code={}, error={}", request.getCode(), e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("微信登录异常: code={}", request.getCode(), e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    /**
     * 用户名密码注册
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "使用用户名密码注册，注册成功后自动登录")
    public ResponseEntity<ApiResponse<LoginResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        log.info("用户注册请求: username={}", request.getUsername());

        try {
            LoginResponse loginResponse = userService.register(request);

            log.info("用户注册成功: userId={}, username={}",
                    loginResponse.getUserId(), request.getUsername());

            return ResponseEntity.ok(ApiResponse.success(loginResponse));
        } catch (BizException e) {
            log.warn("用户注册失败: username={}, error={}",
                    request.getUsername(), e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("用户注册异常: username={}", request.getUsername(), e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    /**
     * Web端用户名密码登录
     */
    @PostMapping("/web-login")
    @Operation(summary = "Web端登录", description = "使用用户名密码登录，Token通过响应体返回")
    public ResponseEntity<ApiResponse<LoginResponse>> webLogin(
            @Valid @RequestBody WebLoginRequest request) {
        log.info("Web端登录请求: username={}", request.getUsername());

        try {
            LoginResponse loginResponse = userService.loginByWeb(
                request.getUsername(),
                request.getPassword()
            );

            log.info("Web端登录成功: userId={}, username={}",
                loginResponse.getUserId(), request.getUsername());

            return ResponseEntity.ok(ApiResponse.success(loginResponse));
        } catch (BizException e) {
            log.warn("Web端登录失败: username={}, error={}",
                request.getUsername(), e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("Web端登录异常: username={}", request.getUsername(), e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新Token", description = "使用refreshToken获取新的accessToken")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        log.info("刷新Token请求");

        try {
            String refreshToken = request.refreshToken();
            if (refreshToken == null || refreshToken.isBlank()) {
                return ResponseEntity.ok(ApiResponse.error(400, "refreshToken不能为空"));
            }

            // 验证refreshToken
            if (!jwtUtil.validateToken(refreshToken)) {
                log.warn("刷新Token失败: refreshToken无效");
                return ResponseEntity.ok(ApiResponse.error(15002, "Refresh Token无效或已过期"));
            }

            // 确认是refresh token类型
            String tokenType = jwtUtil.getTokenType(refreshToken);
            if (!"refresh".equals(tokenType)) {
                log.warn("刷新Token失败: token类型不是refresh");
                return ResponseEntity.ok(ApiResponse.error(15002, "Token类型错误"));
            }

            // 获取用户ID
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);

            // 生成新的accessToken
            String newAccessToken = jwtUtil.generateToken(userId, "USER");
            Long expiresIn = 1800L;

            log.info("刷新Token成功: userId={}", userId);

            LoginResponse loginResponse = LoginResponse.builder()
                    .accessToken(newAccessToken)
                    .refreshToken(refreshToken)
                    .tokenType("Bearer")
                    .expiresIn(expiresIn)
                    .userId(userId)
                    .build();

            return ResponseEntity.ok(ApiResponse.success(loginResponse));
        } catch (Exception e) {
            log.error("刷新Token异常", e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "登出", description = "用户登出")
    public ResponseEntity<ApiResponse<Void>> logout() {
        log.info("用户已登出");
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 刷新Token请求DTO
     */
    public record RefreshTokenRequest(
            String refreshToken
    ) {}
}
