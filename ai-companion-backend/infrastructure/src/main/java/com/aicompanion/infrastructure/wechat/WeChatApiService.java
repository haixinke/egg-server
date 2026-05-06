package com.aicompanion.infrastructure.wechat;

/**
 * 微信API服务接口
 *
 * @author AI Companion Team
 */
public interface WeChatApiService {

    /**
     * 小程序Code换取Session
     *
     * @param code 微信小程序登录code
     * @return Session响应（包含openid、session_key、unionid）
     * @throws WeChatApiException API调用失败
     */
    WeChatSessionResponse code2Session(String code);

    /**
     * Web扫码登录
     *
     * @param code 微信Web登录code
     * @return Web登录响应（包含access_token、openid等）
     * @throws WeChatApiException API调用失败
     */
    WeChatWebLoginResponse webLogin(String code);

    /**
     * 构建Code2Session请求URL
     *
     * @param code 微信小程序登录code
     * @return 请求URL
     */
    String buildCode2SessionUrl(String code);
}
