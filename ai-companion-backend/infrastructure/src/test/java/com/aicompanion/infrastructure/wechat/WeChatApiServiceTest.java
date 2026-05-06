package com.aicompanion.infrastructure.wechat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * 微信API服务测试
 *
 * TDD流程: RED → GREEN → REFACTOR
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("微信API服务测试")
class WeChatApiServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private WeChatApiServiceImpl weChatApiService;

    @Test
    @DisplayName("小程序Code换取Session成功应返回OpenID和SessionKey")
    void code2Session_success_shouldReturnOpenidAndSessionKey() {
        // Given
        String code = "071abc2w3def45";
        String mockResponse = """
            {
                "openid": "oXXXXxCXXXXXXXXXXXXXXXXXXXXX",
                "session_key": "XXXXXX",
                "unionid": "oXXXXXXXXXXXXXXXXXXXXX"
            }
            """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(mockResponse);

        weChatApiService.setRestTemplate(restTemplate);
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When
        WeChatSessionResponse response = weChatApiService.code2Session(code);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getOpenid()).isEqualTo("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");
        assertThat(response.getSessionKey()).isEqualTo("XXXXXX");
        assertThat(response.getUnionid()).isEqualTo("oXXXXXXXXXXXXXXXXXXXXX");
    }

    @Test
    @DisplayName("小程序Code无效应抛出异常")
    void code2Session_invalidCode_shouldThrowException() {
        // Given
        String code = "invalid_code";
        String mockResponse = """
            {
                "errcode": 40029,
                "errmsg": "invalid code"
            }
            """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(mockResponse);

        weChatApiService.setRestTemplate(restTemplate);
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When & Then
        assertThatThrownBy(() -> weChatApiService.code2Session(code))
                .isInstanceOf(WeChatApiException.class)
                .hasMessageContaining("invalid code")
                .satisfies(e -> {
                    WeChatApiException ex = (WeChatApiException) e;
                    assertThat(ex.getErrorCode()).isEqualTo(40029);
                });
    }

    @Test
    @DisplayName("小程序Code已使用应抛出异常")
    void code2Session_codeUsed_shouldThrowException() {
        // Given
        String code = "used_code";
        String mockResponse = """
            {
                "errcode": 40163,
                "errmsg": "code been used"
            }
            """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(mockResponse);

        weChatApiService.setRestTemplate(restTemplate);
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When & Then
        assertThatThrownBy(() -> weChatApiService.code2Session(code))
                .isInstanceOf(WeChatApiException.class)
                .hasMessageContaining("code been used")
                .satisfies(e -> {
                    WeChatApiException ex = (WeChatApiException) e;
                    assertThat(ex.getErrorCode()).isEqualTo(40163);
                });
    }

    @Test
    @DisplayName("构建请求URL应包含所有必需参数")
    void buildRequestUrl_shouldContainAllRequiredParams() {
        // Given
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When
        String url = weChatApiService.buildCode2SessionUrl("test_code");

        // Then
        assertThat(url).contains("appid=test_appid");
        assertThat(url).contains("secret=test_secret");
        assertThat(url).contains("js_code=test_code");
        assertThat(url).contains("grant_type=authorization_code");
    }

    @Test
    @DisplayName("Web扫码登录成功应返回AccessToken和OpenID")
    void webLogin_success_shouldReturnAccessTokenAndOpenid() {
        // Given
        String code = "web_login_code";
        String mockResponse = """
            {
                "access_token": "53_XXXXXXXXXXXXXXXXXXXXXX",
                "expires_in": 7200,
                "refresh_token": "53_XXXXXXXXXXXXXXXXXXXXXXXX",
                "openid": "oXXXXxCXXXXXXXXXXXXXXXXXXXXX",
                "scope": "snsapi_login",
                "unionid": "oXXXXXXXXXXXXXXXXXXXXX"
            }
            """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(mockResponse);

        weChatApiService.setRestTemplate(restTemplate);
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When
        WeChatWebLoginResponse response = weChatApiService.webLogin(code);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("53_XXXXXXXXXXXXXXXXXXXXXX");
        assertThat(response.getOpenid()).isEqualTo("oXXXXxCXXXXXXXXXXXXXXXXXXXXX");
        assertThat(response.getExpiresIn()).isEqualTo(7200);
    }

    @Test
    @DisplayName("Web扫码登录失败应抛出异常")
    void webLogin_failure_shouldThrowException() {
        // Given
        String code = "invalid_web_code";
        String mockResponse = """
            {
                "errcode": 40029,
                "errmsg": "invalid code"
            }
            """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(mockResponse);

        weChatApiService.setRestTemplate(restTemplate);
        weChatApiService.setAppId("test_appid");
        weChatApiService.setAppSecret("test_secret");

        // When & Then
        assertThatThrownBy(() -> weChatApiService.webLogin(code))
                .isInstanceOf(WeChatApiException.class)
                .hasMessageContaining("invalid code");
    }
}
