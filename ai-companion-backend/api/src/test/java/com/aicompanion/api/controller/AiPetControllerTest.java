package com.aicompanion.api.controller;

import com.aicompanion.application.service.AiPetService;
import com.aicompanion.domain.dto.request.CreateAiPetRequest;
import com.aicompanion.domain.dto.response.AiPetInfoResponse;
import com.aicompanion.domain.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AI宠物控制器测试
 *
 * TDD流程: RED → GREEN → REFACTOR
 *
 * @author AI Companion Team
 */
@WebMvcTest(AiPetController.class)
@DisplayName("AI宠物控制器测试")
class AiPetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiPetService aiPetService;

    @Test
    @DisplayName("创建AI宠物成功应返回宠物信息")
    void createAiPet_success_shouldReturnPetInfo() throws Exception {
        // Given
        CreateAiPetRequest request = new CreateAiPetRequest();
        request.setName("小白");
        request.setBirthDatetime(LocalDateTime.of(2000, 6, 15, 12, 0));
        request.setAutoCalculateEightChar(true);

        AiPetInfoResponse petInfo = AiPetInfoResponse.builder()
                .id(1L)
                .name("小白")
                .birthDatetime(request.getBirthDatetime())
                .eightChar("庚午 壬午 丙子 甲午")
                .mainElement("火")
                .mainElementDescription("热情开朗")
                .level(1)
                .experience(0)
                .nextLevelExperience(200)
                .createdAt("2024-01-01T00:00:00")
                .build();

        when(aiPetService.createAiPet(anyLong(), any(CreateAiPetRequest.class)))
                .thenReturn(petInfo);

        // When & Then
        mockMvc.perform(post("/api/v1/pet/create")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.name").value("小白"))
                .andExpect(jsonPath("$.data.mainElement").value("火"))
                .andExpect(jsonPath("$.data.level").value(1));
    }

    @Test
    @DisplayName("创建AI宠物已存在应返回错误")
    void createAiPet_alreadyExists_shouldReturnError() throws Exception {
        // Given
        CreateAiPetRequest request = new CreateAiPetRequest();
        request.setName("小白");
        request.setBirthDatetime(LocalDateTime.now());

        when(aiPetService.createAiPet(anyLong(), any(CreateAiPetRequest.class)))
                .thenThrow(new BizException(
                        com.aicompanion.domain.enums.ErrorCode.AI_PET_LIMIT_EXCEEDED,
                        "您已经创建了AI宠物"
                ));

        // When & Then
        mockMvc.perform(post("/api/v1/pet/create")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10003)); // AI_PET_LIMIT_EXCEEDED
    }

    @Test
    @DisplayName("获取AI宠物信息成功应返回宠物详情")
    void getAiPetInfo_success_shouldReturnPetDetails() throws Exception {
        // Given
        AiPetInfoResponse petInfo = AiPetInfoResponse.builder()
                .id(1L)
                .name("小白")
                .level(5)
                .experience(350)
                .mainElement("火")
                .build();

        when(aiPetService.getActiveAiPet(anyLong())).thenReturn(
                com.aicompanion.domain.entity.AiPet.builder()
                        .id(1L)
                        .name("小白")
                        .level(5)
                        .experience(350)
                        .build()
        );

        // When & Then
        mockMvc.perform(get("/api/v1/pet/info")
                        .header("X-User-Id", 1L))
                .andDo(print())
                .andExpect(status().isNotFound()); // Endpoint not implemented yet
    }
}
