package com.aicompanion.api.controller;

import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.domain.enums.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web端登录功能测试
 *
 * 测试用户名密码登录、Token返回、错误处理
 *
 * @author AI Companion Team
 */
@WebMvcTest(AuthController.class)
class AuthControllerWebLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    @DisplayName("Web登录成功应该返回Token和用户信息")
    void shouldLoginSuccessfullyAndReturnToken() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("testuser", "password123");

        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken("mock-jwt-token")
                .refreshToken("mock-refresh-token")
                .tokenType("Bearer")
                .expiresIn(1800L)
                .userId(1L)
                .build();

        when(userService.loginByWeb("testuser", "password123"))
                .thenReturn(loginResponse);

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.accessToken").value("mock-jwt-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(1800));
    }

    @Test
    @DisplayName("Web登录失败应该返回错误信息（用户不存在）")
    void shouldReturnErrorWhenUserNotFound() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("nonexistent", "password");

        when(userService.loginByWeb("nonexistent", "password"))
                .thenThrow(new BizException(ErrorCode.USER_NOT_FOUND, "用户名或密码错误"));

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10001))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    @DisplayName("Web登录失败应该返回错误信息（密码错误）")
    void shouldReturnErrorWhenPasswordIncorrect() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("testuser", "wrongpassword");

        when(userService.loginByWeb("testuser", "wrongpassword"))
                .thenThrow(new BizException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误"));

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(15006))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    @DisplayName("Web登录失败应该返回错误信息（用户被禁用）")
    void shouldReturnErrorWhenUserDisabled() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("disableduser", "password");

        when(userService.loginByWeb("disableduser", "password"))
                .thenThrow(new BizException(ErrorCode.USER_DISABLED, "用户已被禁用"));

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10003))
                .andExpect(jsonPath("$.message").value("用户已被禁用"));
    }

    @Test
    @DisplayName("请求参数验证失败（用户名为空）")
    void shouldReturnValidationErrorWhenUsernameMissing() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("", "password");

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(userService, never()).loginByWeb(any(), any());
    }

    @Test
    @DisplayName("请求参数验证失败（密码为空）")
    void shouldReturnValidationErrorWhenPasswordMissing() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("testuser", "");

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isBadRequest());

        verify(userService, never()).loginByWeb(any(), any());
    }

    @Test
    @DisplayName("登出应该返回成功")
    void shouldLogoutSuccessfully() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("系统异常应该返回通用错误信息")
    void shouldReturnGenericErrorOnSystemException() throws Exception {
        // Given
        WebLoginRequest loginRequest = new WebLoginRequest("testuser", "password");

        when(userService.loginByWeb("testuser", "password"))
                .thenThrow(new RuntimeException("Database connection failed"));

        // When & Then
        mockMvc.perform(post("/api/v1/auth/web-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("系统异常"));
    }

    /**
     * Web登录请求DTO（测试用）
     */
    public static class WebLoginRequest {
        public String username;
        public String password;

        public WebLoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }
    }
}
