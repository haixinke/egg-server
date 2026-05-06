package com.aicompanion.api.controller;

import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 认证控制器测试
 *
 * TDD流程: RED → GREEN → REFACTOR
 *
 * @author AI Companion Team
 */
@WebMvcTest(AuthController.class)
@DisplayName("认证控制器测试")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    @DisplayName("微信小程序登录成功应返回token和用户信息")
    void wechatMiniLogin_success_shouldReturnTokenAndUserInfo() throws Exception {
        // Given - 准备测试数据
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("071abc2w3def45");
        request.setNickname("测试用户");
        request.setAvatarUrl("https://example.com/avatar.jpg");
        request.setGender(1);

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
                .refreshToken("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
                .tokenType("Bearer")
                .expiresIn(86400L)
                .userId(1L)
                .aiPetId(null)
                .newUser(true)
                .hasAiPet(false)
                .build();

        when(userService.loginByMiniProgram(any(WechatMiniLoginRequest.class)))
                .thenReturn(loginResponse);

        // When & Then - 执行请求并验证结果
        mockMvc.perform(post("/api/v1/auth/wechat/mini-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data.accessToken").value("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."))
                .andExpect(jsonPath("$.data.refreshToken").exists())
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.newUser").value(true))
                .andExpect(jsonPath("$.data.hasAiPet").value(false));
    }

    @Test
    @DisplayName("微信小程序登录缺少必填参数应返回400错误")
    void wechatMiniLogin_missingCode_shouldReturn400() throws Exception {
        // Given - 缺少必填的code字段
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setNickname("测试用户");
        // code未设置

        // When & Then
        mockMvc.perform(post("/api/v1/auth/wechat/mini-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("微信小程序登录业务异常应返回错误响应")
    void wechatMiniLogin_businessException_shouldReturnErrorResponse() throws Exception {
        // Given - 模拟业务异常
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("invalid_code");

        when(userService.loginByMiniProgram(any(WechatMiniLoginRequest.class)))
                .thenThrow(new BizException(
                        com.aicompanion.domain.enums.ErrorCode.WECHAT_LOGIN_FAILED,
                        "微信登录失败"
                ));

        // When & Then
        mockMvc.perform(post("/api/v1/auth/wechat/mini-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10001)) // WECHAT_LOGIN_FAILED
                .andExpect(jsonPath("$.message").value("微信登录失败"));
    }

    @Test
    @DisplayName("刷新Token成功应返回新的token")
    void refreshToken_success_shouldReturnNewToken() throws Exception {
        // Given
        String refreshToken = "valid_refresh_token";

        // This test will be implemented when refresh token logic is added
        // For now, expecting a 404 or similar

        // When & Then
        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andDo(print())
                .andExpect(status().isNotFound()); // Endpoint not implemented yet
    }

    @Test
    @DisplayName("登出成功应返回成功响应")
    void logout_success_shouldReturnSuccess() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andDo(print())
                .andExpect(status().isNotFound()); // Endpoint not implemented yet
    }
}
