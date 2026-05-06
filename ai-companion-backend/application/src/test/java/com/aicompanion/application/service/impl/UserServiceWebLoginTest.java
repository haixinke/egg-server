package com.aicompanion.application.service.impl;

import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.UserMapper;
import com.aicompanion.infrastructure.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Web端登录单元测试
 *
 * 验证：
 * 1. 用户名密码验证逻辑
 * 2. 用户状态检查
 * 3. Token生成
 * 4. 错误处理
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
class UserServiceWebLoginTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private AiPetMapper aiPetMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserServiceImpl userService;

    private User testUser;
    private AiPet testAiPet;

    @BeforeEach
    void setUp() {
        // 创建测试用户
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("$2a$10$encodedPassword");  // BCrypt加密后的密码
        testUser.setNickname("测试用户");
        testUser.setStatus(1);  // 正常状态

        // 创建测试AI宠物
        testAiPet = new AiPet();
        testAiPet.setId(1L);
        testAiPet.setName("小AI");
        testAiPet.setLevel(1);
    }

    @Test
    @DisplayName("✅ Web登录成功：正确的用户名和密码")
    void shouldLoginSuccessfullyWithCorrectCredentials() {
        // Given
        String username = "testuser";
        String password = "rawPassword";

        when(userMapper.selectByUsername(username)).thenReturn(testUser);
        when(passwordEncoder.matches(password, testUser.getPassword())).thenReturn(true);
        when(aiPetMapper.selectActiveByUserId(testUser.getId())).thenReturn(testAiPet);
        when(jwtUtil.generateToken(testUser.getId(), "USER")).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(testUser.getId(), "USER")).thenReturn("refresh-token");

        // When
        var response = userService.loginByWeb(username, password);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(1800L);  // 30分钟
        assertThat(response.getHasAiPet()).isTrue();
        assertThat(response.getNewUser()).isFalse();

        verify(userMapper).selectByUsername(username);
        verify(passwordEncoder).matches(password, testUser.getPassword());
        verify(jwtUtil).generateToken(testUser.getId(), "USER");
        verify(jwtUtil).generateRefreshToken(testUser.getId(), "USER");
    }

    @Test
    @DisplayName("✅ Web登录成功：没有AI宠物")
    void shouldLoginSuccessfullyWithoutAiPet() {
        // Given
        String username = "testuser";
        String password = "rawPassword";

        when(userMapper.selectByUsername(username)).thenReturn(testUser);
        when(passwordEncoder.matches(password, testUser.getPassword())).thenReturn(true);
        when(aiPetMapper.selectActiveByUserId(testUser.getId())).thenReturn(null);  // 没有AI宠物
        when(jwtUtil.generateToken(testUser.getId(), "USER")).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(testUser.getId(), "USER")).thenReturn("refresh-token");

        // When
        var response = userService.loginByWeb(username, password);

        // Then
        assertThat(response.getHasAiPet()).isFalse();
        assertThat(response.getAiPetId()).isNull();
    }

    @Test
    @DisplayName("❌ Web登录失败：用户名为空")
    void shouldFailWhenUsernameIsNull() {
        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb(null, "password"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("用户名不能为空");

        verify(userMapper, never()).selectByUsername(any());
    }

    @Test
    @DisplayName("❌ Web登录失败：用户名为空字符串")
    void shouldFailWhenUsernameIsEmpty() {
        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb("", "password"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("用户名不能为空");

        verify(userMapper, never()).selectByUsername(any());
    }

    @Test
    @DisplayName("❌ Web登录失败：密码为空")
    void shouldFailWhenPasswordIsNull() {
        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb("testuser", null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("密码不能为空");

        verify(userMapper, never()).selectByUsername(any());
    }

    @Test
    @DisplayName("❌ Web登录失败：用户不存在")
    void shouldFailWhenUserNotFound() {
        // Given
        String username = "nonexistent";

        when(userMapper.selectByUsername(username)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb(username, "password"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> {
                    BizException ex = (BizException) e;
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.USER_NOT_FOUND.getCode());
                });

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    @DisplayName("❌ Web登录失败：密码错误")
    void shouldFailWhenPasswordIncorrect() {
        // Given
        String username = "testuser";
        String wrongPassword = "wrongPassword";

        when(userMapper.selectByUsername(username)).thenReturn(testUser);
        when(passwordEncoder.matches(wrongPassword, testUser.getPassword())).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb(username, wrongPassword))
                .isInstanceOf(BizException.class)
                .satisfies(e -> {
                    BizException ex = (BizException) e;
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS.getCode());
                });
    }

    @Test
    @DisplayName("❌ Web登录失败：用户被禁用")
    void shouldFailWhenUserDisabled() {
        // Given
        testUser.setStatus(0);  // 禁用状态

        when(userMapper.selectByUsername("testuser")).thenReturn(testUser);

        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb("testuser", "password"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> {
                    BizException ex = (BizException) e;
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.USER_DISABLED.getCode());
                });

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    @DisplayName("✅ Web登录：密码字段为null应该视为无效")
    void shouldFailWhenPasswordFieldIsNull() {
        // Given
        testUser.setPassword(null);

        when(userMapper.selectByUsername("testuser")).thenReturn(testUser);

        // When & Then
        assertThatThrownBy(() -> userService.loginByWeb("testuser", "password"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> {
                    BizException ex = (BizException) e;
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS.getCode());
                });

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    @DisplayName("✅ Token有效期应该是30分钟")
    void tokenExpirationShouldBe30Minutes() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(aiPetMapper.selectActiveByUserId(testUser.getId())).thenReturn(testAiPet);
        when(jwtUtil.generateToken(any(), any())).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("refresh-token");

        // When
        var response = userService.loginByWeb("testuser", "password");

        // Then
        assertThat(response.getExpiresIn()).isEqualTo(1800L);  // 30分钟 = 1800秒
    }

    @Test
    @DisplayName("✅ Token类型应该是Bearer")
    void tokenTypeShouldBeBearer() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(aiPetMapper.selectActiveByUserId(testUser.getId())).thenReturn(testAiPet);
        when(jwtUtil.generateToken(any(), any())).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any(), any())).thenReturn("refresh-token");

        // When
        var response = userService.loginByWeb("testuser", "password");

        // Then
        assertThat(response.getTokenType()).isEqualTo("Bearer");
    }
}
