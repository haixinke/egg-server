package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.MessageService;
import com.aicompanion.domain.dto.request.SendMessageRequest;
import com.aicompanion.domain.dto.response.MessageResponse;
import com.aicompanion.domain.dto.response.SendMessageResponse;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * MessageController 测试类
 *
 * TDD 测试用例：
 * 1. 发送消息 - 成功、参数校验失败、对话不存在、消息幂等性
 * 2. 获取消息历史 - 成功、对话不存在、limit参数边界
 *
 * @author AI Companion Team
 */
@WebMvcTest(MessageController.class)
@DisplayName("消息控制器测试")
class MessageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MessageService messageService;

    @MockBean
    private JwtUtil jwtUtil;

    private static final String VALID_TOKEN = "Bearer valid_jwt_token";
    private static final Long USER_ID = 1L;
    private static final Long CONVERSATION_ID = 1L;
    private static final String MESSAGE_ID = "msg_uuid_12345";

    @BeforeEach
    void setUp() {
        // Mock JWT 解析
        when(jwtUtil.validateToken(anyString())).thenReturn(true);
        when(jwtUtil.getUserIdFromToken(anyString())).thenReturn(USER_ID);
        when(jwtUtil.getUserTypeFromToken(anyString())).thenReturn("USER");
    }

    @Nested
    @DisplayName("发送消息 API 测试")
    class SendMessageTests {

        @Test
        @DisplayName("发送消息 - 成功")
        void sendMessage_success() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("你好，今天天气怎么样？");
            request.setMessageId(MESSAGE_ID);

            SendMessageResponse response = SendMessageResponse.builder()
                    .userMessageId(1L)
                    .aiMessageId(2L)
                    .aiContent("你好！今天天气晴朗，温度适宜，适合出门散步。")
                    .createdAt(LocalDateTime.now())
                    .build();

            when(messageService.sendMessage(eq(USER_ID), any(SendMessageRequest.class)))
                    .thenReturn(response);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("success"))
                    .andExpect(jsonPath("$.data.userMessageId").value(1L))
                    .andExpect(jsonPath("$.data.aiMessageId").value(2L))
                    .andExpect(jsonPath("$.data.aiContent").isString())
                    .andExpect(jsonPath("$.data.createdAt").isNotEmpty());

            verify(messageService, times(1)).sendMessage(eq(USER_ID), any(SendMessageRequest.class));
        }

        @Test
        @DisplayName("发送消息 - 对话ID为空")
        void sendMessage_conversationIdNull() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(null);
            request.setContent("你好");
            request.setMessageId(MESSAGE_ID);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).sendMessage(anyLong(), any(SendMessageRequest.class));
        }

        @Test
        @DisplayName("发送消息 - 内容为空")
        void sendMessage_contentEmpty() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("");
            request.setMessageId(MESSAGE_ID);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).sendMessage(anyLong(), any(SendMessageRequest.class));
        }

        @Test
        @DisplayName("发送消息 - 内容超长")
        void sendMessage_contentTooLong() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("a".repeat(5001)); // 超过5000字符
            request.setMessageId(MESSAGE_ID);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).sendMessage(anyLong(), any(SendMessageRequest.class));
        }

        @Test
        @DisplayName("发送消息 - 消息ID为空")
        void sendMessage_messageIdNull() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("你好");
            request.setMessageId(null);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).sendMessage(anyLong(), any(SendMessageRequest.class));
        }

        @Test
        @DisplayName("发送消息 - 对话不存在")
        void sendMessage_conversationNotFound() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(999L);
            request.setContent("你好");
            request.setMessageId(MESSAGE_ID);

            when(messageService.sendMessage(eq(USER_ID), any(SendMessageRequest.class)))
                    .thenThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONVERSATION_NOT_FOUND));

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(12001))
                    .andExpect(jsonPath("$.message").value("对话不存在"));
        }

        @Test
        @DisplayName("发送消息 - 内容违规")
        void sendMessage_contentViolation() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("违规内容");
            request.setMessageId(MESSAGE_ID);

            when(messageService.sendMessage(eq(USER_ID), any(SendMessageRequest.class)))
                    .thenThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONTENT_VIOLATION));

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(16001))
                    .andExpect(jsonPath("$.message").value("内容违规"));
        }

        @Test
        @DisplayName("发送消息 - 无Token")
        void sendMessage_noToken() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("你好");
            request.setMessageId(MESSAGE_ID);

            when(jwtUtil.validateToken(any())).thenReturn(false);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401));
        }

        @Test
        @DisplayName("发送消息 - 幂等性检查（重复消息ID）")
        void sendMessage_idempotence() throws Exception {
            // given
            SendMessageRequest request = new SendMessageRequest();
            request.setConversationId(CONVERSATION_ID);
            request.setContent("你好");
            request.setMessageId(MESSAGE_ID);

            // 模拟幂等性检查返回已存在
            when(messageService.checkMessageIdempotence(eq(CONVERSATION_ID), eq(MESSAGE_ID)))
                    .thenReturn(true);

            // 当消息已存在时，应该返回已保存的消息
            SendMessageResponse existingResponse = SendMessageResponse.builder()
                    .userMessageId(1L)
                    .aiMessageId(2L)
                    .aiContent("之前的回复")
                    .createdAt(LocalDateTime.now())
                    .build();
            when(messageService.sendMessage(eq(USER_ID), any(SendMessageRequest.class)))
                    .thenReturn(existingResponse);

            // when & then
            mockMvc.perform(post("/api/v1/message/send")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.aiContent").value("之前的回复"));
        }
    }

    @Nested
    @DisplayName("获取消息历史 API 测试")
    class GetMessageHistoryTests {

        @Test
        @DisplayName("获取消息历史 - 成功")
        void getMessageHistory_success() throws Exception {
            // given
            List<MessageResponse> messages = Arrays.asList(
                    MessageResponse.builder()
                            .id(1L)
                            .conversationId(CONVERSATION_ID)
                            .role(1) // 用户
                            .content("你好")
                            .createdAt(LocalDateTime.now())
                            .build(),
                    MessageResponse.builder()
                            .id(2L)
                            .conversationId(CONVERSATION_ID)
                            .role(2) // AI
                            .content("你好！有什么我可以帮助你的吗？")
                            .createdAt(LocalDateTime.now())
                            .build()
            );

            when(messageService.getMessageHistory(eq(CONVERSATION_ID), eq(50)))
                    .thenReturn(messages);

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "50"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].role").value(1))
                    .andExpect(jsonPath("$.data[0].content").value("你好"))
                    .andExpect(jsonPath("$.data[1].role").value(2))
                    .andExpect(jsonPath("$.data[1].content").value("你好！有什么我可以帮助你的吗？"));

            verify(messageService, times(1)).getMessageHistory(CONVERSATION_ID, 50);
        }

        @Test
        @DisplayName("获取消息历史 - 空历史")
        void getMessageHistory_empty() throws Exception {
            // given
            when(messageService.getMessageHistory(eq(CONVERSATION_ID), eq(50)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "50"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("获取消息历史 - 使用默认limit")
        void getMessageHistory_defaultLimit() throws Exception {
            // given
            when(messageService.getMessageHistory(eq(CONVERSATION_ID), eq(50)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(messageService, times(1)).getMessageHistory(CONVERSATION_ID, 50);
        }

        @Test
        @DisplayName("获取消息历史 - limit参数边界值（最小）")
        void getMessageHistory_minLimit() throws Exception {
            // given
            when(messageService.getMessageHistory(eq(CONVERSATION_ID), eq(1)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(messageService, times(1)).getMessageHistory(CONVERSATION_ID, 1);
        }

        @Test
        @DisplayName("获取消息历史 - limit参数边界值（最大）")
        void getMessageHistory_maxLimit() throws Exception {
            // given
            when(messageService.getMessageHistory(eq(CONVERSATION_ID), eq(100)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "100"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(messageService, times(1)).getMessageHistory(CONVERSATION_ID, 100);
        }

        @Test
        @DisplayName("获取消息历史 - limit超出最大值")
        void getMessageHistory_limitExceeded() throws Exception {
            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "101"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).getMessageHistory(anyLong(), anyInt());
        }

        @Test
        @DisplayName("获取消息历史 - limit为负数")
        void getMessageHistory_negativeLimit() throws Exception {
            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(messageService, never()).getMessageHistory(anyLong(), anyInt());
        }

        @Test
        @DisplayName("获取消息历史 - 对话ID为空")
        void getMessageHistory_conversationIdNull() throws Exception {
            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .header("Authorization", VALID_TOKEN)
                            .param("limit", "50"))
                    .andExpect(status().isBadRequest()); // Spring MVC 会返回 400 对于缺失的 @RequestParam
        }

        @Test
        @DisplayName("获取消息历史 - 无Token")
        void getMessageHistory_noToken() throws Exception {
            // given
            when(jwtUtil.validateToken(any())).thenReturn(false);

            // when & then
            mockMvc.perform(get("/api/v1/message/history")
                            .param("conversationId", String.valueOf(CONVERSATION_ID))
                            .param("limit", "50"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }
}
