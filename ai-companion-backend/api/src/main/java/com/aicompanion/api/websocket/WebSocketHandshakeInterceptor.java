package com.aicompanion.api.websocket;

import com.aicompanion.infrastructure.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket握手拦截器
 * 在WebSocket连接建立前进行JWT认证
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    private static final String TOKEN_PARAM = "token";
    private static final String USER_ID_ATTR = "userId";
    private static final String USER_TYPE_ATTR = "userType";

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {

        // 从查询参数中获取token
        String query = request.getURI().getQuery();
        if (query == null || !query.contains(TOKEN_PARAM + "=")) {
            log.warn("WebSocket握手失败: 缺少token参数");
            return false;
        }

        String token = extractToken(query);
        if (token == null || token.isBlank()) {
            log.warn("WebSocket握手失败: token为空");
            return false;
        }

        // 验证token
        if (!jwtUtil.validateToken(token)) {
            log.warn("WebSocket握手失败: token无效");
            return false;
        }

        // 检查token是否过期
        if (jwtUtil.isTokenExpired(token)) {
            log.warn("WebSocket握手失败: token已过期");
            return false;
        }

        try {
            // 提取用户信息并存储到WebSocket Session属性中
            Long userId = jwtUtil.getUserIdFromToken(token);
            String userType = jwtUtil.getUserTypeFromToken(token);

            attributes.put(USER_ID_ATTR, userId);
            attributes.put(USER_TYPE_ATTR, userType);

            log.info("WebSocket握手成功: userId={}, userType={}", userId, userType);
            return true;

        } catch (Exception e) {
            log.error("WebSocket握手失败: 解析token异常", e);
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {

        if (exception != null) {
            log.error("WebSocket握手后发生异常", exception);
        }
    }

    /**
     * 从查询字符串中提取token
     *
     * @param query 查询字符串
     * @return token值
     */
    private String extractToken(String query) {
        String[] params = query.split("&");
        for (String param : params) {
            String[] keyValue = param.split("=");
            if (keyValue.length == 2 && TOKEN_PARAM.equals(keyValue[0])) {
                return keyValue[1];
            }
        }
        return null;
    }
}
