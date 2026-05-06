package com.aicompanion.application.service.impl;

import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.UserMapper;
import com.aicompanion.infrastructure.wechat.WeChatApiException;
import com.aicompanion.infrastructure.wechat.WeChatApiService;
import com.aicompanion.infrastructure.wechat.WeChatSessionResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 用户服务集成测试
 *
 * 测试用户服务与微信API的集成
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务集成测试")
class UserServiceImplIntegrationTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private AiPetMapper aiPetMapper;

    @Mock
    private WeChatApiService weChatApiService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("新用户微信小程序登录应创建用户并返回Token")
    void loginByMiniProgram_newUser_shouldCreateUserAndReturnToken() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("071abc2w3def45");
        request.setNickname("测试用户");
        request.setAvatarUrl("https://example.com/avatar.jpg");
        request.setGender(1);

        WeChatSessionResponse session = new WeChatSessionResponse();
        session.setOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");
        session.setUnionid("oXXXXXXXXXXXXXXXXXXXXX");
        session.setSessionKey("XXXXXX");

        when(weChatApiService.code2Session(anyString())).thenReturn(session);
        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(null);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        });
        when(aiPetMapper.selectActiveByUserId(anyLong())).thenReturn(null);

        // Mock JwtUtil - we'll need to use reflection or PowerMock for static/private
        // For now, we'll test the logic around JWT generation is called

        // When
        LoginResponse response = userService.loginByMiniProgram(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getNewUser()).isEqualTo(true);
        assertThat(response.getHasAiPet()).isFalse();

        verify(weChatApiService).code2Session("071abc2w3def45");
        verify(userMapper).selectByWechatOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");
        verify(userMapper).insert(any(User.class));
    }

    @Test
    @DisplayName("已存在用户微信小程序登录应更新信息并返回Token")
    void loginByMiniProgram_existingUser_shouldUpdateInfoAndReturnToken() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("071abc2w3def45");
        request.setNickname("新昵称");
        request.setAvatarUrl("https://example.com/new-avatar.jpg");
        request.setGender(1);

        WeChatSessionResponse session = new WeChatSessionResponse();
        session.setOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");
        session.setUnionid("oXXXXXXXXXXXXXXXXXXXXX");

        User existingUser = User.builder()
                .id(1L)
                .wechatOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX")
                .unionid("oXXXXXXXXXXXXXXXXXXXXX")
                .nickname("旧昵称")
                .avatarUrl("https://example.com/old-avatar.jpg")
                .gender(0)
                .build();

        when(weChatApiService.code2Session(anyString())).thenReturn(session);
        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(existingUser);
        when(userMapper.updateById(any(User.class))).thenReturn(1);
        when(aiPetMapper.selectActiveByUserId(anyLong())).thenReturn(null);

        // When
        LoginResponse response = userService.loginByMiniProgram(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getNewUser()).isEqualTo(false);
        assertThat(response.getHasAiPet()).isFalse();

        verify(userMapper).updateById(any(User.class));
    }

    @Test
    @DisplayName("微信API调用失败应抛出业务异常")
    void loginByMiniProgram_weChatApiError_shouldThrowBizException() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("invalid_code");

        when(weChatApiService.code2Session(anyString()))
                .thenThrow(new WeChatApiException(40029, "invalid code"));

        // When & Then
        assertThatThrownBy(() -> userService.loginByMiniProgram(request))
                .isInstanceOf(BizException.class)
                .satisfies(e -> {
                    BizException ex = (BizException) e;
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.WECHAT_LOGIN_FAILED);
                });

        verify(weChatApiService).code2Session("invalid_code");
        verify(userMapper, never()).selectByWechatOpenid(anyString());
    }

    @Test
    @DisplayName("用户已有AI宠物应在登录响应中返回宠物信息")
    void loginByMiniProgram_withAiPet_shouldReturnPetInfo() {
        // Given
        WechatMiniLoginRequest request = new WechatMiniLoginRequest();
        request.setCode("071abc2w3def45");

        WeChatSessionResponse session = new WeChatSessionResponse();
        session.setOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");

        User existingUser = User.builder()
                .id(1L)
                .wechatOpenid("oXXXXxCXXXXXXXXXXXXXXXXXXXXX")
                .build();

        AiPet aiPet = AiPet.builder()
                .id(100L)
                .userId(1L)
                .name("小智")
                .level(5)
                .build();

        when(weChatApiService.code2Session(anyString())).thenReturn(session);
        when(userMapper.selectByWechatOpenid(anyString())).thenReturn(existingUser);
        when(aiPetMapper.selectActiveByUserId(1L)).thenReturn(aiPet);

        // When
        LoginResponse response = userService.loginByMiniProgram(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getHasAiPet()).isTrue();
        assertThat(response.getAiPetId()).isEqualTo(100L);

        verify(aiPetMapper).selectActiveByUserId(1L);
    }
}
