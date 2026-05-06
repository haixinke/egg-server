package com.aicompanion.application.service;

import com.aicompanion.domain.dto.request.RegisterRequest;
import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.dto.response.UserInfoResponse;
import com.aicompanion.domain.entity.User;

/**
 * 用户服务接口
 *
 * @author AI Companion Team
 */
public interface UserService {

    /**
     * 微信小程序登录
     *
     * @param request 登录请求
     * @return 登录响应（包含Token、用户信息）
     */
    LoginResponse loginByMiniProgram(WechatMiniLoginRequest request);

    /**
     * Web端用户名密码登录
     *
     * @param username 用户名
     * @param password 密码
     * @return 登录响应（包含Token、用户信息）
     */
    LoginResponse loginByWeb(String username, String password);

    /**
     * 用户名密码注册
     *
     * @param request 注册请求
     * @return 登录响应（注册成功后自动登录）
     */
    LoginResponse register(RegisterRequest request);

    /**
     * 根据用户ID查询用户信息
     *
     * @param userId 用户ID
     * @return 用户信息响应
     */
    UserInfoResponse getUserInfo(Long userId);

    /**
     * 根据用户ID查询用户实体
     *
     * @param userId 用户ID
     * @return 用户实体
     */
    User getUserById(Long userId);

    /**
     * 根据微信OpenID查询用户
     *
     * @param openid 微信OpenID
     * @return 用户实体，不存在则返回null
     */
    User getUserByOpenid(String openid);

    /**
     * 创建新用户
     *
     * @param user 用户实体
     * @return 创建后的用户实体
     */
    User createUser(User user);

    /**
     * 更新用户信息
     *
     * @param userId 用户ID
     * @param user 用户实体（包含需要更新的字段）
     * @return 更新后的用户实体
     */
    User updateUser(Long userId, User user);

    /**
     * 检查用户是否已创建AI宠物
     *
     * @param userId 用户ID
     * @return true-已创建，false-未创建
     */
    boolean hasAiPet(Long userId);
}
