package com.aicompanion.infrastructure.wechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 微信API服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class WeChatApiServiceImpl implements WeChatApiService {

    @Value("${wechat.mini-program.appid:}")
    private String appId;

    @Value("${wechat.mini-program.secret:}")
    private String appSecret;

    @Value("${wechat.mini-program.code2session-url:https://api.weixin.qq.com/sns/jscode2session}")
    private String code2SessionUrl;

    @Value("${wechat.web.appid:}")
    private String webAppId;

    @Value("${wechat.web.secret:}")
    private String webAppSecret;

    @Value("${wechat.web.login-url:https://open.weixin.qq.com/connect/qrconnect}")
    private String webLoginUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // For testing purposes
    @Setter
    private RestTemplate restTemplateOverride;

    public WeChatApiServiceImpl() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public WeChatApiServiceImpl(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public WeChatSessionResponse code2Session(String code) {
        log.info("调用微信小程序Code2Session API: code={}", code);

        String url = buildCode2SessionUrl(code);
        RestTemplate template = restTemplateOverride != null ? restTemplateOverride : restTemplate;

        try {
            String jsonResponse = template.getForObject(url, String.class);
            log.debug("微信API响应: {}", jsonResponse);

            JsonNode jsonNode = objectMapper.readTree(jsonResponse);
            WeChatSessionResponse response = new WeChatSessionResponse();

            if (jsonNode.has("errcode")) {
                int errcode = jsonNode.get("errcode").asInt();
                String errmsg = jsonNode.has("errmsg") ? jsonNode.get("errmsg").asText() : "未知错误";

                response.setErrorCode(errcode);
                response.setErrorMessage(errmsg);

                log.error("微信API返回错误: errcode={}, errmsg={}", errcode, errmsg);
                throw new WeChatApiException(errcode, errmsg);
            }

            response.setOpenid(jsonNode.has("openid") ? jsonNode.get("openid").asText() : null);
            response.setSessionKey(jsonNode.has("session_key") ? jsonNode.get("session_key").asText() : null);
            response.setUnionid(jsonNode.has("unionid") ? jsonNode.get("unionid").asText() : null);

            log.info("成功获取Session: openid={}", response.getOpenid());
            return response;

        } catch (WeChatApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用微信API失败", e);
            throw new WeChatApiException("调用微信API失败: " + e.getMessage());
        }
    }

    @Override
    public WeChatWebLoginResponse webLogin(String code) {
        log.info("调用微信Web扫码登录API: code={}", code);

        String url = buildWebLoginUrl(code);
        RestTemplate template = restTemplateOverride != null ? restTemplateOverride : restTemplate;

        try {
            String jsonResponse = template.getForObject(url, String.class);
            log.debug("微信API响应: {}", jsonResponse);

            JsonNode jsonNode = objectMapper.readTree(jsonResponse);
            WeChatWebLoginResponse response = new WeChatWebLoginResponse();

            if (jsonNode.has("errcode")) {
                int errcode = jsonNode.get("errcode").asInt();
                String errmsg = jsonNode.has("errmsg") ? jsonNode.get("errmsg").asText() : "未知错误";

                response.setErrorCode(errcode);
                response.setErrorMessage(errmsg);

                log.error("微信API返回错误: errcode={}, errmsg={}", errcode, errmsg);
                throw new WeChatApiException(errcode, errmsg);
            }

            response.setAccessToken(jsonNode.has("access_token") ? jsonNode.get("access_token").asText() : null);
            response.setExpiresIn(jsonNode.has("expires_in") ? jsonNode.get("expires_in").asInt() : null);
            response.setRefreshToken(jsonNode.has("refresh_token") ? jsonNode.get("refresh_token").asText() : null);
            response.setOpenid(jsonNode.has("openid") ? jsonNode.get("openid").asText() : null);
            response.setScope(jsonNode.has("scope") ? jsonNode.get("scope").asText() : null);
            response.setUnionid(jsonNode.has("unionid") ? jsonNode.get("unionid").asText() : null);

            log.info("成功获取Web登录信息: openid={}", response.getOpenid());
            return response;

        } catch (WeChatApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用微信API失败", e);
            throw new WeChatApiException("调用微信API失败: " + e.getMessage());
        }
    }

    @Override
    public String buildCode2SessionUrl(String code) {
        return String.format("%s?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                code2SessionUrl, appId, appSecret, code);
    }

    private String buildWebLoginUrl(String code) {
        return String.format("%s?appid=%s&secret=%s&code=%s&grant_type=authorization_code",
                webLoginUrl, webAppId, webAppSecret, code);
    }

    // Setters for testing
    public void setRestTemplate(RestTemplate restTemplate) {
        this.restTemplateOverride = restTemplate;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }
}
