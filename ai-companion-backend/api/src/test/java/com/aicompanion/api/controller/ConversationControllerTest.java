package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.ConversationService;
import com.aicompanion.domain.dto.request.CreateConversationRequest;
import com.aicompanion.domain.dto.response.ConversationDetailResponse;
import com.aicompanion.domain.dto.response.ConversationResponse;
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
 * ConversationController 测试类
 *
 * TDD 测试用例：
 * 1. 创建对话 - 成功、参数校验失败、AI宠物不存在
 * 2. 获取对话列表 - 成功、分页参数边界
 * 3. 获取对话详情 - 成功、对话不存在、无权访问
 * 4. 更新对话标题 - 成功、标题为空、标题超长、对话不存在
 * 5. 删除对话 - 成功、对话不存在、无权删除
 *
 * @author AI Companion Team
 */
@WebMvcTest(ConversationController.class)
@DisplayName("对话控制器测试")
class ConversationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ConversationService conversationService;

    @MockBean
    private JwtUtil jwtUtil;

    private static final String VALID_TOKEN = "Bearer valid_jwt_token";
    private static final Long USER_ID = 1L;
    private static final Long AI_PET_ID = 1L;
    private static final Long CONVERSATION_ID = 1L;

    @BeforeEach
    void setUp() {
        // Mock JWT 解析
        when(jwtUtil.validateToken(anyString())).thenReturn(true);
        when(jwtUtil.getUserIdFromToken(anyString())).thenReturn(USER_ID);
        when(jwtUtil.getUserTypeFromToken(anyString())).thenReturn("USER");
    }

    @Nested
    @DisplayName("创建对话 API 测试")
    class CreateConversationTests {

        @Test
        @DisplayName("创建对话 - 成功")
        void createConversation_success() throws Exception {
            // given
            CreateConversationRequest request = new CreateConversationRequest();
            request.setAiPetId(AI_PET_ID);
            request.setTitle("测试对话");

            ConversationResponse response = ConversationResponse.builder()
                    .id(CONVERSATION_ID)
                    .aiPetId(AI_PET_ID)
                    .title("测试对话")
                    .messageCount(0)
                    .lastMessageAt(null)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            when(conversationService.createConversation(eq(USER_ID), any(CreateConversationRequest.class)))
                    .thenReturn(response);

            // when & then
            mockMvc.perform(post("/api/v1/conversation/create")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("success"))
                    .andExpect(jsonPath("$.data.id").value(CONVERSATION_ID))
                    .andExpect(jsonPath("$.data.title").value("测试对话"))
                    .andExpect(jsonPath("$.data.aiPetId").value(AI_PET_ID))
                    .andExpect(jsonPath("$.data.messageCount").value(0));

            verify(conversationService, times(1)).createConversation(eq(USER_ID), any(CreateConversationRequest.class));
        }

        @Test
        @DisplayName("创建对话 - AI宠物ID为空")
        void createConversation_aiPetIdNull() throws Exception {
            // given
            CreateConversationRequest request = new CreateConversationRequest();
            request.setAiPetId(null);
            request.setTitle("测试对话");

            // when & then
            mockMvc.perform(post("/api/v1/conversation/create")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(conversationService, never()).createConversation(anyLong(), any(CreateConversationRequest.class));
        }

        @Test
        @DisplayName("创建对话 - 标题超长")
        void createConversation_titleTooLong() throws Exception {
            // given
            CreateConversationRequest request = new CreateConversationRequest();
            request.setAiPetId(AI_PET_ID);
            request.setTitle("a".repeat(257)); // 超过256字符

            // when & then
            mockMvc.perform(post("/api/v1/conversation/create")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(conversationService, never()).createConversation(anyLong(), any(CreateConversationRequest.class));
        }

        @Test
        @DisplayName("创建对话 - AI宠物不存在")
        void createConversation_aiPetNotFound() throws Exception {
            // given
            CreateConversationRequest request = new CreateConversationRequest();
            request.setAiPetId(999L);
            request.setTitle("测试对话");

            when(conversationService.createConversation(eq(USER_ID), any(CreateConversationRequest.class)))
                    .thenThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.AI_PET_NOT_FOUND));

            // when & then
            mockMvc.perform(post("/api/v1/conversation/create")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(11001))
                    .andExpect(jsonPath("$.message").value("AI宠物不存在"));
        }

        @Test
        @DisplayName("创建对话 - 无Token")
        void createConversation_noToken() throws Exception {
            // given
            CreateConversationRequest request = new CreateConversationRequest();
            request.setAiPetId(AI_PET_ID);
            request.setTitle("测试对话");

            when(jwtUtil.validateToken(any())).thenReturn(false);

            // when & then
            mockMvc.perform(post("/api/v1/conversation/create")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }

    @Nested
    @DisplayName("获取对话列表 API 测试")
    class GetConversationListTests {

        @Test
        @DisplayName("获取对话列表 - 成功")
        void getConversationList_success() throws Exception {
            // given
            List<ConversationResponse> conversations = Arrays.asList(
                    ConversationResponse.builder()
                            .id(1L)
                            .aiPetId(AI_PET_ID)
                            .title("对话1")
                            .messageCount(10)
                            .lastMessageAt(LocalDateTime.now())
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build(),
                    ConversationResponse.builder()
                            .id(2L)
                            .aiPetId(AI_PET_ID)
                            .title("对话2")
                            .messageCount(5)
                            .lastMessageAt(LocalDateTime.now())
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build()
            );

            when(conversationService.getConversationList(eq(USER_ID), eq(1), eq(10)))
                    .thenReturn(conversations);

            // when & then
            mockMvc.perform(get("/api/v1/conversation/list")
                            .header("Authorization", VALID_TOKEN)
                            .param("pageNum", "1")
                            .param("pageSize", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].title").value("对话1"))
                    .andExpect(jsonPath("$.data[1].title").value("对话2"));

            verify(conversationService, times(1)).getConversationList(USER_ID, 1, 10);
        }

        @Test
        @DisplayName("获取对话列表 - 空列表")
        void getConversationList_empty() throws Exception {
            // given
            when(conversationService.getConversationList(eq(USER_ID), eq(1), eq(10)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/conversation/list")
                            .header("Authorization", VALID_TOKEN)
                            .param("pageNum", "1")
                            .param("pageSize", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("获取对话列表 - 使用默认分页参数")
        void getConversationList_defaultParams() throws Exception {
            // given
            when(conversationService.getConversationList(eq(USER_ID), eq(1), eq(10)))
                    .thenReturn(List.of());

            // when & then
            mockMvc.perform(get("/api/v1/conversation/list")
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(conversationService, times(1)).getConversationList(USER_ID, 1, 10);
        }

        @Test
        @DisplayName("获取对话列表 - 无效的分页参数（负数）")
        void getConversationList_invalidPageParams() throws Exception {
            // when & then
            mockMvc.perform(get("/api/v1/conversation/list")
                            .header("Authorization", VALID_TOKEN)
                            .param("pageNum", "-1")
                            .param("pageSize", "0"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    @Nested
    @DisplayName("获取对话详情 API 测试")
    class GetConversationDetailTests {

        @Test
        @DisplayName("获取对话详情 - 成功")
        void getConversationDetail_success() throws Exception {
            // given
            ConversationDetailResponse response = ConversationDetailResponse.builder()
                    .id(CONVERSATION_ID)
                    .userId(USER_ID)
                    .aiPetId(AI_PET_ID)
                    .title("测试对话")
                    .messageCount(10)
                    .lastMessageAt(LocalDateTime.now())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            when(conversationService.getConversationDetail(CONVERSATION_ID))
                    .thenReturn(response);

            // when & then
            mockMvc.perform(get("/api/v1/conversation/{id}", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.id").value(CONVERSATION_ID))
                    .andExpect(jsonPath("$.data.title").value("测试对话"))
                    .andExpect(jsonPath("$.data.messageCount").value(10));

            verify(conversationService, times(1)).getConversationDetail(CONVERSATION_ID);
        }

        @Test
        @DisplayName("获取对话详情 - 对话不存在")
        void getConversationDetail_notFound() throws Exception {
            // given
            when(conversationService.getConversationDetail(999L))
                    .thenThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONVERSATION_NOT_FOUND));

            // when & then
            mockMvc.perform(get("/api/v1/conversation/{id}", 999)
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(12001))
                    .andExpect(jsonPath("$.message").value("对话不存在"));
        }

        @Test
        @DisplayName("获取对话详情 - 无效ID")
        void getConversationDetail_invalidId() throws Exception {
            // when & then
            mockMvc.perform(get("/api/v1/conversation/{id}", "invalid")
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("更新对话标题 API 测试")
    class UpdateConversationTitleTests {

        @Test
        @DisplayName("更新对话标题 - 成功")
        void updateConversationTitle_success() throws Exception {
            // given
            String requestBody = "{\"title\":\"新标题\"}";

            doNothing().when(conversationService).updateConversationTitle(CONVERSATION_ID, "新标题");

            // when & then
            mockMvc.perform(put("/api/v1/conversation/{id}/title", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("success"));

            verify(conversationService, times(1)).updateConversationTitle(CONVERSATION_ID, "新标题");
        }

        @Test
        @DisplayName("更新对话标题 - 标题为空")
        void updateConversationTitle_empty() throws Exception {
            // given
            String requestBody = "{\"title\":\"\"}";

            // when & then
            mockMvc.perform(put("/api/v1/conversation/{id}/title", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(conversationService, never()).updateConversationTitle(anyLong(), anyString());
        }

        @Test
        @DisplayName("更新对话标题 - 标题超长")
        void updateConversationTitle_tooLong() throws Exception {
            // given
            String requestBody = "{\"title\":\"" + "a".repeat(257) + "\"}";

            // when & then
            mockMvc.perform(put("/api/v1/conversation/{id}/title", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(conversationService, never()).updateConversationTitle(anyLong(), anyString());
        }

        @Test
        @DisplayName("更新对话标题 - 对话不存在")
        void updateConversationTitle_conversationNotFound() throws Exception {
            // given
            String requestBody = "{\"title\":\"新标题\"}";

            doThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONVERSATION_NOT_FOUND))
                    .when(conversationService).updateConversationTitle(999L, "新标题");

            // when & then
            mockMvc.perform(put("/api/v1/conversation/{id}/title", 999)
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(12001))
                    .andExpect(jsonPath("$.message").value("对话不存在"));
        }

        @Test
        @DisplayName("更新对话标题 - 无效ID")
        void updateConversationTitle_invalidId() throws Exception {
            // given
            String requestBody = "{\"title\":\"新标题\"}";

            // when & then
            mockMvc.perform(put("/api/v1/conversation/{id}/title", "invalid")
                            .header("Authorization", VALID_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("删除对话 API 测试")
    class DeleteConversationTests {

        @Test
        @DisplayName("删除对话 - 成功")
        void deleteConversation_success() throws Exception {
            // given
            doNothing().when(conversationService).deleteConversation(CONVERSATION_ID);

            // when & then
            mockMvc.perform(delete("/api/v1/conversation/{id}", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("success"));

            verify(conversationService, times(1)).deleteConversation(CONVERSATION_ID);
        }

        @Test
        @DisplayName("删除对话 - 对话不存在")
        void deleteConversation_notFound() throws Exception {
            // given
            doThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONVERSATION_NOT_FOUND))
                    .when(conversationService).deleteConversation(999L);

            // when & then
            mockMvc.perform(delete("/api/v1/conversation/{id}", 999)
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(12001))
                    .andExpect(jsonPath("$.message").value("对话不存在"));
        }

        @Test
        @DisplayName("删除对话 - 无权访问")
        void deleteConversation_accessDenied() throws Exception {
            // given
            doThrow(new BizException(com.aicompanion.domain.enums.ErrorCode.CONVERSATION_ACCESS_DENIED))
                    .when(conversationService).deleteConversation(CONVERSATION_ID);

            // when & then
            mockMvc.perform(delete("/api/v1/conversation/{id}", CONVERSATION_ID)
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(12002))
                    .andExpect(jsonPath("$.message").value("无权访问此对话"));
        }

        @Test
        @DisplayName("删除对话 - 无效ID")
        void deleteConversation_invalidId() throws Exception {
            // when & then
            mockMvc.perform(delete("/api/v1/conversation/{id}", "invalid")
                            .header("Authorization", VALID_TOKEN))
                    .andExpect(status().isBadRequest());
        }
    }
}
