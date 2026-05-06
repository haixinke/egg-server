package com.aicompanion.api.config;

import com.aicompanion.api.websocket.ChatWebSocketHandler;
import com.aicompanion.api.websocket.WebSocketHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket配置类
 * 配置WebSocket端点和处理器
 *
 * @author AI Companion Team
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler chatWebSocketHandler;
    private final WebSocketHandshakeInterceptor handshakeInterceptor;

    /**
     * WebSocket端点路径
     */
    public static final String WEBSOCKET_ENDPOINT = "/ws";

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatWebSocketHandler, WEBSOCKET_ENDPOINT)
                .addInterceptors(handshakeInterceptor)
                .setAllowedOrigins("*");  // TODO: 生产环境需要配置允许的域名
    }
}
