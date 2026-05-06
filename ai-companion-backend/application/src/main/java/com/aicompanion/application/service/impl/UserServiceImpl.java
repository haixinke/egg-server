package com.aicompanion.application.service.impl;

import com.aicompanion.domain.dto.request.RegisterRequest;
import com.aicompanion.domain.dto.request.WechatMiniLoginRequest;
import com.aicompanion.domain.dto.response.LoginResponse;
import com.aicompanion.domain.dto.response.UserInfoResponse;
import com.aicompanion.application.service.AiPetService;
import com.aicompanion.application.service.UserService;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.UserMapper;
import com.aicompanion.infrastructure.util.JwtUtil;
import com.aicompanion.infrastructure.wechat.WeChatApiException;
import com.aicompanion.infrastructure.wechat.WeChatApiService;
import com.aicompanion.infrastructure.wechat.WeChatSessionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final AiPetMapper aiPetMapper;
    @Autowired
    private JwtUtil jwtUtil;
    private final AiPetService aiPetService;
    private final WeChatApiService weChatApiService;
    @Autowired
    private PasswordEncoder passwordEncoder;  // ✅ 用于密码验证

    @Override
    @Transactional
    public LoginResponse loginByMiniProgram(WechatMiniLoginRequest request) {
        log.info("微信小程序登录: code={}", request.getCode());

        // 调用微信API获取openid和session_key
        WeChatSessionResponse session;
        try {
            session = weChatApiService.code2Session(request.getCode());
        } catch (WeChatApiException e) {
            log.error("微信API调用失败: errcode={}, errmsg={}", e.getErrorCode(), e.getMessage());
            throw new BizException(ErrorCode.WECHAT_LOGIN_FAILED, "微信登录失败: " + e.getMessage());
        }

        String openid = session.getOpenid();
        String unionid = session.getUnionid();

        // 根据openid查询用户
        User user = userMapper.selectByWechatOpenid(openid);

        boolean isNewUser = (user == null);

        if (isNewUser) {
            // 创建新用户
            user = User.builder()
                    .wechatOpenid(openid)
                    .unionid(unionid)
                    .nickname(request.getNickname())
                    .avatarUrl(request.getAvatarUrl())
                    .gender(request.getGender())
                    .build();

            userMapper.insert(user);
            log.info("创建新用户: userId={}", user.getId());
        } else {
            // 更新用户信息
            if (request.getNickname() != null) {
                user.setNickname(request.getNickname());
            }
            if (request.getAvatarUrl() != null) {
                user.setAvatarUrl(request.getAvatarUrl());
            }
            userMapper.updateById(user);
        }

        // 查询AI宠物
        AiPet aiPet = aiPetMapper.selectActiveByUserId(user.getId());
        boolean hasAiPet = (aiPet != null);

        // 生成JWT Token
        // ✅ 安全修复：缩短Access Token有效期至30分钟（原24小时过长）
        String accessToken = jwtUtil.generateToken(user.getId(), "USER");
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), "USER");

        // ✅ 过期时间：30分钟（1800秒）
        Long expiresIn = 1800L;

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(expiresIn)
                .userId(user.getId())
                .aiPetId(hasAiPet ? aiPet.getId() : null)
                .newUser(isNewUser)
                .hasAiPet(hasAiPet)
                .build();
    }

    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request) {
        log.info("用户注册: username={}", request.getUsername());

        // 检查用户名唯一性
        User existingUser = userMapper.selectByUsername(request.getUsername());
        if (existingUser != null) {
            throw new BizException(ErrorCode.USER_ALREADY_EXISTS, "用户名已存在");
        }

        // 创建用户
        String nickname = (request.getNickname() != null && !request.getNickname().isBlank())
                ? request.getNickname()
                : request.getUsername();
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = User.builder()
                .username(request.getUsername())
                .password(encodedPassword)
                .nickname(nickname)
                .status(1)
                .build();

        userMapper.insert(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), request.getUsername());

        // 生成JWT Token
        String accessToken = jwtUtil.generateToken(user.getId(), "USER");
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), "USER");
        Long expiresIn = 1800L;

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(expiresIn)
                .userId(user.getId())
                .newUser(true)
                .hasAiPet(false)
                .build();
    }

    @Override
    @Transactional
    public LoginResponse loginByWeb(String username, String password) {
        log.info("Web端登录: username={}", username);

        // ✅ 安全验证：输入参数校验
        if (username == null || username.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "密码不能为空");
        }

        // 根据用户名查询用户
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            log.warn("Web登录失败: 用户不存在 - username={}", username);
            throw new BizException(ErrorCode.USER_NOT_FOUND, "用户名或密码错误");
        }

        // ✅ 安全验证：检查用户状态
        if (!user.isActive()) {
            log.warn("Web登录失败: 用户已禁用 - username={}", username);
            throw new BizException(ErrorCode.USER_DISABLED, "用户已被禁用");
        }

        // ✅ 安全验证：密码验证（使用BCrypt）
        if (user.getPassword() == null || !passwordEncoder.matches(password, user.getPassword())) {
            log.warn("Web登录失败: 密码错误 - username={}", username);
            throw new BizException(ErrorCode.INVALID_CREDENTIALS, "用户名或密码错误");
        }

        // 查询AI宠物
        AiPet aiPet = aiPetMapper.selectActiveByUserId(user.getId());
        boolean hasAiPet = (aiPet != null);

        // 生成JWT Token（30分钟有效期）
        String accessToken = jwtUtil.generateToken(user.getId(), "USER");
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), "USER");

        Long expiresIn = 1800L;  // 30分钟

        log.info("Web端登录成功: userId={}, username={}", user.getId(), username);

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(expiresIn)
                .userId(user.getId())
                .aiPetId(hasAiPet ? aiPet.getId() : null)
                .newUser(false)
                .hasAiPet(hasAiPet)
                .build();
    }

    @Override
    public UserInfoResponse getUserInfo(Long userId) {
        User user = getUserById(userId);

        // 查询AI宠物信息
        AiPet aiPet = aiPetMapper.selectActiveByUserId(userId);

        return UserInfoResponse.builder()
                .id(user.getId())
                .wechatOpenid(user.getWechatOpenid())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .gender(user.getGender())
                .genderDescription(user.getGenderDescription())
                .birthDate(user.getBirthDate())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : null)
                .aiPetId(aiPet != null ? aiPet.getId() : null)
                .aiPetName(aiPet != null ? aiPet.getName() : null)
                .aiPetLevel(aiPet != null ? aiPet.getLevel() : null)
                .build();
    }

    @Override
    public User getUserById(Long userId) {
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND, "用户不存在: userId=" + userId);
        }

        return user;
    }

    @Override
    public User getUserByOpenid(String openid) {
        if (openid == null || openid.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "微信OpenID不能为空");
        }

        return userMapper.selectByWechatOpenid(openid);
    }

    @Override
    @Transactional
    public User createUser(User user) {
        if (user == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户信息不能为空");
        }

        // 检查openid是否已存在
        User existingUser = userMapper.selectByWechatOpenid(user.getWechatOpenid());
        if (existingUser != null) {
            throw new BizException(ErrorCode.USER_ALREADY_EXISTS, "用户已存在");
        }

        userMapper.insert(user);
        log.info("创建用户成功: userId={}", user.getId());

        return user;
    }

    @Override
    @Transactional
    public User updateUser(Long userId, User user) {
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }

        User existingUser = getUserById(userId);

        // 更新字段
        if (user.getNickname() != null) {
            existingUser.setNickname(user.getNickname());
        }
        if (user.getAvatarUrl() != null) {
            existingUser.setAvatarUrl(user.getAvatarUrl());
        }
        if (user.getGender() != null) {
            existingUser.setGender(user.getGender());
        }
        if (user.getBirthDate() != null) {
            existingUser.setBirthDate(user.getBirthDate());
        }

        userMapper.updateById(existingUser);
        log.info("更新用户信息成功: userId={}", userId);

        return existingUser;
    }

    @Override
    public boolean hasAiPet(Long userId) {
        if (userId == null) {
            return false;
        }

        AiPet aiPet = aiPetMapper.selectActiveByUserId(userId);
        return aiPet != null;
    }
}
