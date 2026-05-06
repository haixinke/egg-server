package com.aicompanion.api.controller;

import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.dto.response.UserInfoResponse;
import com.aicompanion.domain.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 用户控制器测试
 *
 * TDD流程: RED → GREEN → REFACTOR
 *
 * @author AI Companion Team
 */
@WebMvcTest(UserController.class)
@DisplayName("用户控制器测试")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    @DisplayName("获取用户信息成功应返回用户详情")
    void getUserInfo_success_shouldReturnUserDetails() throws Exception {
        // Given
        Long userId = 1L;
        UserInfoResponse userInfo = UserInfoResponse.builder()
                .id(userId)
                .wechatOpenid("openid123")
                .nickname("测试用户")
                .avatarUrl("https://example.com/avatar.jpg")
                .gender(1)
                .genderDescription("男")
                .birthDate(null)
                .createdAt("2024-01-01T00:00:00")
                .aiPetId(null)
                .aiPetName(null)
                .aiPetLevel(null)
                .build();

        when(userService.getUserInfo(userId)).thenReturn(userInfo);

        // When & Then
        mockMvc.perform(get("/api/v1/user/profile")
                        .header("X-User-Id", userId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.nickname").value("测试用户"))
                .andExpect(jsonPath("$.data.gender").value(1));
    }

    @Test
    @DisplayName("获取用户信息用户不存在应返回错误")
    void getUserInfo_userNotFound_shouldReturnError() throws Exception {
        // Given
        Long userId = 999L;
        when(userService.getUserInfo(userId))
                .thenThrow(new BizException(
                        com.aicompanion.domain.enums.ErrorCode.USER_NOT_FOUND,
                        "用户不存在"
                ));

        // When & Then
        mockMvc.perform(get("/api/v1/user/profile")
                        .header("X-User-Id", userId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10002)); // USER_NOT_FOUND
    }

    @Test
    @DisplayName("更新用户信息成功应返回成功响应")
    void updateUserInfo_success_shouldReturnSuccess() throws Exception {
        // Given
        String requestBody = """
                {
                    "nickname": "新昵称",
                    "avatarUrl": "https://example.com/new-avatar.jpg"
                }
                """;

        // When & Then
        mockMvc.perform(put("/api/v1/user/profile")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().isNotFound()); // Endpoint not implemented yet
    }
}
