package com.aicompanion.application.service.impl;

import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.dto.response.UserInfoResponse;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.UserMapper;
import com.aicompanion.infrastructure.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 用户服务测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务测试")
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private AiPetMapper aiPetMapper;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("新用户微信小程序登录应创建用户并返回token")
    void loginByMiniProgram_newUser_shouldCreateUserAndReturnToken() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("test_code_123");
        request.setNickname("测试用户");
        request.setAvatarUrl("https://example.com/avatar.jpg");
        request.setGender(1);

        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(null);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            user.setCreatedAt(LocalDateTime.now());
            return 1;
        });
        when(aiPetMapper.selectActiveByUserId(anyLong())).thenReturn(null);
        when(jwtUtil.generateToken(anyLong(), anyString())).thenReturn("mock_access_token");
        when(jwtUtil.generateRefreshToken(anyLong(), anyString())).thenReturn("mock_refresh_token");

        // When
        LoginResponse response = userService.loginByMiniProgram(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mock_access_token");
        assertThat(response.getRefreshToken()).isEqualTo("mock_refresh_token");
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getNewUser()).isTrue();
        assertThat(response.getHasAiPet()).isFalse();

        verify(userMapper).insert(any(User.class));
        verify(jwtUtil).generateToken(1L, "USER");
        verify(jwtUtil).generateRefreshToken(1L, "USER");
    }

    @Test
    @DisplayName("已存在用户微信小程序登录应更新用户信息并返回token")
    void loginByMiniProgram_existingUser_shouldUpdateUserAndReturnToken() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("test_code_123");
        request.setNickname("更新昵称");
        request.setAvatarUrl("https://example.com/new-avatar.jpg");
        request.setGender(2);

        User existingUser = User.builder()
                .id(1L)
                .wechatOpenid("mock_openid_test_code_123")
                .nickname("旧昵称")
                .gender(1)
                .build();

        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(existingUser);
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        when(aiPetMapper.selectActiveByUserId(anyLong())).thenReturn(null);
        when(jwtUtil.generateToken(anyLong(), anyString())).thenReturn("mock_access_token");
        when(jwtUtil.generateRefreshToken(anyLong(), anyString())).thenReturn("mock_refresh_token");

        // When
        LoginResponse response = userService.loginByMiniProgram(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getNewUser()).isFalse();
        assertThat(response.getHasAiPet()).isFalse();

        verify(userMapper).updateById(any(User.class));
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("获取用户信息应返回用户和AI宠物信息")
    void getUserInfo_shouldReturnUserAndAiPetInfo() {
        // Given
        Long userId = 1L;
        User user = User.builder()
                .id(userId)
                .wechatOpenid("openid123")
                .nickname("测试用户")
                .avatarUrl("https://example.com/avatar.jpg")
                .gender(1)
                .build();

        AiPet aiPet = AiPet.builder()
                .id(1L)
                .userId(userId)
                .name("小白")
                .level(5)
                .build();

        when(userMapper.selectById(userId)).thenReturn(user);
        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(aiPet);

        // When
        UserInfoResponse response = userService.getUserInfo(userId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(userId);
        assertThat(response.getNickname()).isEqualTo("测试用户");
        assertThat(response.getAiPetId()).isEqualTo(1L);
        assertThat(response.getAiPetName()).isEqualTo("小白");
        assertThat(response.getAiPetLevel()).isEqualTo(5);
    }

    @Test
    @DisplayName("获取用户信息时用户不存在应抛出异常")
    void getUserInfo_userNotFound_shouldThrowException() {
        // Given
        Long userId = 999L;
        when(userMapper.selectById(userId)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.getUserInfo(userId))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    @Test
    @DisplayName("根据ID获取用户应返回用户")
    void getUserById_shouldReturnUser() {
        // Given
        Long userId = 1L;
        User user = User.builder()
                .id(userId)
                .wechatOpenid("openid123")
                .build();

        when(userMapper.selectById(userId)).thenReturn(user);

        // When
        User result = userService.getUserById(userId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("根据ID获取用户时ID为空应抛出异常")
    void getUserById_nullId_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> userService.getUserById(null))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("根据ID获取用户时用户不存在应抛出异常")
    void getUserById_userNotFound_shouldThrowException() {
        // Given
        Long userId = 999L;
        when(userMapper.selectById(userId)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.getUserById(userId))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    @Test
    @DisplayName("根据OpenID获取用户应返回用户")
    void getUserByOpenid_shouldReturnUser() {
        // Given
        String openid = "openid123";
        User user = User.builder()
                .id(1L)
                .wechatOpenid(openid)
                .build();

        when(userMapper.selectByWechatOpenid(openid)).thenReturn(user);

        // When
        User result = userService.getUserByOpenid(openid);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getWechatOpenid()).isEqualTo(openid);
    }

    @Test
    @DisplayName("根据OpenID获取用户时OpenID为空应抛出异常")
    void getUserByOpenid_nullOpenid_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> userService.getUserByOpenid(null))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("创建用户应成功")
    void createUser_shouldSucceed() {
        // Given
        User user = User.builder()
                .wechatOpenid("new_openid")
                .nickname("新用户")
                .build();

        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(null);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return 1;
        });

        // When
        User result = userService.createUser(user);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(userMapper).insert(user);
    }

    @Test
    @DisplayName("创建用户时用户已存在应抛出异常")
    void createUser_userExists_shouldThrowException() {
        // Given
        User user = User.builder()
                .wechatOpenid("existing_openid")
                .build();

        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(new User());

        // When & Then
        assertThatThrownBy(() -> userService.createUser(user))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_ALREADY_EXISTS);

        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("更新用户信息应成功")
    void updateUser_shouldSucceed() {
        // Given
        Long userId = 1L;
        User existingUser = User.builder()
                .id(userId)
                .wechatOpenid("openid123")
                .nickname("旧昵称")
                .build();

        User updateData = User.builder()
                .nickname("新昵称")
                .avatarUrl("https://example.com/new-avatar.jpg")
                .gender(2)
                .build();

        when(userMapper.selectById(userId)).thenReturn(existingUser);
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // When
        User result = userService.updateUser(userId, updateData);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getNickname()).isEqualTo("新昵称");
        assertThat(result.getAvatarUrl()).isEqualTo("https://example.com/new-avatar.jpg");
        assertThat(result.getGender()).isEqualTo(2);

        verify(userMapper).updateById(existingUser);
    }

    @Test
    @DisplayName("检查用户是否有AI宠物应返回true")
    void hasAiPet_hasPet_shouldReturnTrue() {
        // Given
        Long userId = 1L;
        AiPet aiPet = AiPet.builder().id(1L).userId(userId).build();

        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(aiPet);

        // When
        boolean result = userService.hasAiPet(userId);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("检查用户是否有AI宠物无宠物应返回false")
    void hasAiPet_noPet_shouldReturnFalse() {
        // Given
        Long userId = 1L;
        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(null);

        // When
        boolean result = userService.hasAiPet(userId);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("检查用户是否有AI宠物时用户ID为null应返回false")
    void hasAiPet_nullUserId_shouldReturnFalse() {
        // When
        boolean result = userService.hasAiPet(null);

        // Then
        assertThat(result).isFalse();
        verify(aiPetMapper, never()).selectActiveByUserId(any());
    }
}
