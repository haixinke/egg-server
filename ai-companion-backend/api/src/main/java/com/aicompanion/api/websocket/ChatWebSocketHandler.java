package com.aicompanion.api.websocket;

import com.aicompanion.application.service.MessageService;
import com.aicompanion.domain.dto.request.SendMessageRequest;
import com.aicompanion.domain.dto.response.SendMessageResponse;
import com.aicompanion.domain.dto.websocket.AiCompleteMessage;
import com.aicompanion.domain.dto.websocket.ChatMessage;
import com.aicompanion.domain.dto.websocket.ClientMessage;
import com.aicompanion.domain.dto.websocket.ErrorMessage;
import com.aicompanion.domain.dto.websocket.PongMessage;
import com.aicompanion.domain.dto.websocket.ServerMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket聊天处理器
 * 处理WebSocket连接、消息收发、心跳检测等
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    /**
     * 用户ID到WebSocket Session的映射
     */
    private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    /**
     * Session ID到用户ID的映射
     */
    private final Map<String, Long> sessionUserMap = new ConcurrentHashMap<>();

    private static final String USER_ID_ATTR = "userId";
    private static final String HEARTBEAT_MISSING_COUNT_ATTR = "heartbeatMissingCount";
    private static final int MAX_HEARTBEAT_MISSING_COUNT = 3;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = (Long) session.getAttributes().get(USER_ID_ATTR);
        if (userId == null) {
            log.warn("WebSocket连接建立失败: 未找到用户ID");
            session.close();
            return;
        }

        // 保存session映射
        userSessions.put(userId, session);
        sessionUserMap.put(session.getId(), userId);

        // 初始化心跳计数
        session.getAttributes().put(HEARTBEAT_MISSING_COUNT_ATTR, 0);

        log.info("WebSocket连接建立成功: userId={}, sessionId={}", userId, session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            // 重置心跳计数
            session.getAttributes().put(HEARTBEAT_MISSING_COUNT_ATTR, 0);

            // 解析客户端消息
            ClientMessage clientMessage = objectMapper.readValue(message.getPayload(), ClientMessage.class);

            if (clientMessage == null || clientMessage.getType() == null) {
                sendErrorMessage(session, null, "INVALID_MESSAGE", "消息格式错误");
                return;
            }

            // 根据消息类型处理
            switch (clientMessage.getType()) {
                case "message" -> handleChatMessage(session, (ChatMessage) clientMessage);
                case "ping" -> handlePingMessage(session);
                default -> sendErrorMessage(session, clientMessage.getConversationId(),
                        "UNKNOWN_MESSAGE_TYPE", "未知的消息类型: " + clientMessage.getType());
            }

        } catch (Exception e) {
            log.error("处理WebSocket消息异常", e);
            sendErrorMessage(session, null, "MESSAGE_PARSE_ERROR", "消息解析失败: " + e.getMessage());
        }
    }

    /**
     * 处理聊天消息
     *
     * @param session    WebSocket会话
     * @param chatMessage 聊天消息
     */
    private void handleChatMessage(WebSocketSession session, ChatMessage chatMessage) {
        Long userId = (Long) session.getAttributes().get(USER_ID_ATTR);

        try {
            // 构建请求
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(chatMessage.getConversationId());
            request.setContent(chatMessage.getContent());
            request.setMessageId(chatMessage.getMessageId());

            // 调用MessageService获取AI回复
            SendMessageResponse response = messageService.sendMessage(userId, request);

            // 发送AI回复内容
            sendAiResponse(session, chatMessage.getConversationId(), response);

        } catch (Exception e) {
            log.error("处理聊天消息异常: userId={}, conversationId={}",
                    userId, chatMessage.getConversationId(), e);
            sendErrorMessage(session, chatMessage.getConversationId(),
                    "CHAT_ERROR", "消息处理失败: " + e.getMessage());
        }
    }

    /**
     * 发送AI回复
     *
     * @param session         WebSocket会话
     * @param conversationId  对话ID
     * @param response        AI回复响应
     */
    private void sendAiResponse(WebSocketSession session, Long conversationId, SendMessageResponse response) {
        try {
            String aiContent = response.getAiContent();
            if (aiContent == null || aiContent.isEmpty()) {
                aiContent = "抱歉，我现在无法回复。";
            }

            AiCompleteMessage completeMessage =
                    AiCompleteMessage.of(
                            conversationId,
                            response.getUserMessageId(),
                            response.getAiMessageId(),
                            aiContent
                    );
            sendMessage(session, completeMessage);

        } catch (Exception e) {
            log.error("发送AI回复异常", e);
            sendErrorMessage(session, conversationId, "STREAM_ERROR", "发送失败: " + e.getMessage());
        }
    }

    /**
     * 处理心跳消息
     *
     * @param session WebSocket会话
     */
    private void handlePingMessage(WebSocketSession session) {
        PongMessage pongMessage = PongMessage.create();
        sendMessage(session, pongMessage);
    }

    /**
     * 发送消息到客户端
     *
     * @param session WebSocket会话
     * @param message 消息对象
     */
    private void sendMessage(WebSocketSession session, ServerMessage message) {
        try {
            String payload = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(payload));
        } catch (IOException e) {
            log.error("发送WebSocket消息失败: sessionId={}", session.getId(), e);
        }
    }

    /**
     * 发送错误消息
     *
     * @param session        WebSocket会话
     * @param conversationId 对话ID
     * @param errorCode      错误码
     * @param errorMessage   错误信息
     */
    private void sendErrorMessage(WebSocketSession session, Long conversationId,
                                   String errorCode, String errorMessage) {
        ErrorMessage error =
                ErrorMessage.of(conversationId, errorCode, errorMessage);
        sendMessage(session, error);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误: sessionId={}", session.getId(), exception);

        // 清理session映射
        cleanupSession(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
        log.info("WebSocket连接关闭: sessionId={}, status={}", session.getId(), closeStatus);

        // 清理session映射
        cleanupSession(session);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;  // 不支持部分消息
    }

    /**
     * 清理Session映射
     *
     * @param session WebSocket会话
     */
    private void cleanupSession(WebSocketSession session) {
        Long userId = sessionUserMap.remove(session.getId());
        if (userId != null) {
            userSessions.remove(userId);
        }
    }

    /**
     * 获取用户的WebSocket Session
     *
     * @param userId 用户ID
     * @return WebSocket Session，如果不存在返回null
     */
    public WebSocketSession getUserSession(Long userId) {
        return userSessions.get(userId);
    }

    /**
     * 向指定用户发送消息
     *
     * @param userId  用户ID
     * @param message 消息对象
     * @return 是否发送成功
     */
    public boolean sendToUser(Long userId, ServerMessage message) {
        WebSocketSession session = userSessions.get(userId);
        if (session != null && session.isOpen()) {
            sendMessage(session, message);
            return true;
        }
        return false;
    }
}
