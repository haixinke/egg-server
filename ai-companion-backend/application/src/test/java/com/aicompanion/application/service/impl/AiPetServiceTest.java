package com.aicompanion.application.service.impl;

import com.aicompanion.application.service.domain.EightCharCalculator;
import com.aicompanion.application.service.domain.EightCharCalculator.EightCharResult;
import com.aicompanion.application.service.domain.PersonalityInitService;
import com.aicompanion.domain.dto.request.CreateAiPetRequest;
import com.aicompanion.domain.dto.response.AiPetInfoResponse;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI宠物服务测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AI宠物服务测试")
class AiPetServiceTest {

    @Mock
    private AiPetMapper aiPetMapper;

    @Mock
    private EightCharCalculator eightCharCalculator;

    @Mock
    private PersonalityInitService personalityInitService;

    @InjectMocks
    private AiPetServiceImpl aiPetService;

    @Test
    @DisplayName("创建AI宠物应成功")
    void createAiPet_shouldSucceed() {
        // Given
        Long userId = 1L;
        CreateAiPetRequest request = new CreateAiPetRequest();
        request.setName("小白");
        request.setBirthDatetime(LocalDateTime.of(2000, 6, 15, 12, 0));
        request.setAutoCalculateEightChar(true);

        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(null);
        when(eightCharCalculator.calculate(any(LocalDateTime.class)))
                .thenReturn(EightCharResult.builder()
                        .eightChar("庚午 壬午 丙子 甲午")
                        .mainElement("火")
                        .build());
        when(eightCharCalculator.calculateZodiacSign(any(LocalDateTime.class))).thenReturn("GEMINI");
        when(personalityInitService.initPersonality(eq("火")))
                .thenReturn(Map.of("rationality", 0.5, "empathy", 0.7, "humor", 0.9));
        when(aiPetMapper.insert(any(AiPet.class))).thenAnswer(invocation -> {
            AiPet aiPet = invocation.getArgument(0);
            aiPet.setId(1L);
            return 1;
        });

        // When
        AiPetInfoResponse response = aiPetService.createAiPet(userId, request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getName()).isEqualTo("小白");
        assertThat(response.getMainElement()).isEqualTo("火");
        assertThat(response.getZodiacSign()).isEqualTo("GEMINI");
        assertThat(response.getZodiacSignName()).isEqualTo("双子座");
        assertThat(response.getPersonality().getHumor()).isEqualTo(0.9);
        assertThat(response.getLevel()).isEqualTo(1);

        verify(aiPetMapper).insert(any(AiPet.class));
        verify(eightCharCalculator).calculate(any(LocalDateTime.class));
        verify(eightCharCalculator).calculateZodiacSign(any(LocalDateTime.class));
        verify(personalityInitService).initPersonality(eq("火"));
    }

    @Test
    @DisplayName("创建AI宠物时已有宠物应抛出异常")
    void createAiPet_alreadyExists_shouldThrowException() {
        // Given
        Long userId = 1L;
        CreateAiPetRequest request = new CreateAiPetRequest();
        request.setName("小白");
        request.setBirthDatetime(LocalDateTime.now());
        request.setAutoCalculateEightChar(false);

        AiPet existingPet = AiPet.builder().id(1L).userId(userId).build();
        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(existingPet);

        // When & Then
        assertThatThrownBy(() -> aiPetService.createAiPet(userId, request))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AI_PET_LIMIT_EXCEEDED);

        verify(aiPetMapper, never()).insert(any(AiPet.class));
    }

    @Test
    @DisplayName("创建AI宠物不自动计算八字应使用默认值")
    void createAiPet_notAutoCalculate_shouldUseDefaults() {
        // Given
        Long userId = 1L;
        CreateAiPetRequest request = new CreateAiPetRequest();
        request.setName("小黑");
        request.setBirthDatetime(LocalDateTime.now());
        request.setAutoCalculateEightChar(false);

        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(null);
        when(eightCharCalculator.calculateZodiacSign(any(LocalDateTime.class))).thenReturn("CAPRICORN");
        when(personalityInitService.initPersonality(eq("木")))
                .thenReturn(Map.of("rationality", 0.6, "empathy", 0.9, "humor", 0.5));
        when(aiPetMapper.insert(any(AiPet.class))).thenAnswer(invocation -> {
            AiPet aiPet = invocation.getArgument(0);
            aiPet.setId(1L);
            return 1;
        });

        // When
        AiPetInfoResponse response = aiPetService.createAiPet(userId, request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getMainElement()).isEqualTo("木");
        assertThat(response.getZodiacSign()).isEqualTo("CAPRICORN");
        assertThat(response.getPersonality().getEmpathy()).isEqualTo(0.9);

        verify(eightCharCalculator, never()).calculate(any(LocalDateTime.class));
        verify(eightCharCalculator).calculateZodiacSign(any(LocalDateTime.class));
    }

    @Test
    @DisplayName("根据用户ID获取AI宠物列表应成功")
    void getAiPetsByUserId_shouldSucceed() {
        // Given
        Long userId = 1L;
        when(aiPetMapper.selectByUserId(userId))
                .thenReturn(java.util.List.of(
                        AiPet.builder().id(1L).userId(userId).name("小白").build(),
                        AiPet.builder().id(2L).userId(userId).name("小黑").build()
                ));

        // When
        var result = aiPetService.getAiPetsByUserId(userId);

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("小白");
        assertThat(result.get(1).getName()).isEqualTo("小黑");
    }

    @Test
    @DisplayName("根据用户ID获取AI宠物列表时用户ID为空应抛出异常")
    void getAiPetsByUserId_nullUserId_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> aiPetService.getAiPetsByUserId(null))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("获取用户活跃AI宠物应成功")
    void getActiveAiPet_shouldSucceed() {
        // Given
        Long userId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(1L)
                .userId(userId)
                .name("小白")
                .level(5)
                .build();

        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(aiPet);

        // When
        AiPet result = aiPetService.getActiveAiPet(userId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getLevel()).isEqualTo(5);
    }

    @Test
    @DisplayName("获取用户活跃AI宠物时不存在应抛出异常")
    void getActiveAiPet_notFound_shouldThrowException() {
        // Given
        Long userId = 1L;
        when(aiPetMapper.selectActiveByUserId(userId)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> aiPetService.getActiveAiPet(userId))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AI_PET_NOT_FOUND);
    }

    @Test
    @DisplayName("根据ID获取AI宠物应成功")
    void getAiPetById_shouldSucceed() {
        // Given
        Long aiPetId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(aiPetId)
                .name("小白")
                .level(3)
                .build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);

        // When
        AiPet result = aiPetService.getAiPetById(aiPetId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(aiPetId);
        assertThat(result.getName()).isEqualTo("小白");
    }

    @Test
    @DisplayName("根据ID获取AI宠物时ID为空应抛出异常")
    void getAiPetById_nullId_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> aiPetService.getAiPetById(null))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("根据ID获取AI宠物时不存在应抛出异常")
    void getAiPetById_notFound_shouldThrowException() {
        // Given
        Long aiPetId = 999L;
        when(aiPetMapper.selectById(aiPetId)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> aiPetService.getAiPetById(aiPetId))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AI_PET_NOT_FOUND);
    }

    @Test
    @DisplayName("更新AI性格参数应成功")
    void updatePersonality_shouldSucceed() {
        // Given
        Long aiPetId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(aiPetId)
                .rationality(0.5).empathy(0.7).humor(0.9)
                .version(1)
                .build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);
        when(aiPetMapper.updatePersonalityWithVersion(
                eq(aiPetId), anyDouble(), anyDouble(), anyDouble(), eq(1)))
                .thenReturn(1);

        // When
        boolean result = aiPetService.updatePersonality(aiPetId, 0.01, 0.02, -0.01);

        // Then
        assertThat(result).isTrue();
        verify(aiPetMapper).updatePersonalityWithVersion(eq(aiPetId), eq(0.01), eq(0.02), eq(-0.01), eq(1));
    }

    @Test
    @DisplayName("更新AI性格参数时乐观锁冲突应返回false")
    void updatePersonality_optimisticLockConflict_shouldReturnFalse() {
        // Given
        Long aiPetId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(aiPetId)
                .version(1)
                .build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);
        when(aiPetMapper.updatePersonalityWithVersion(
                eq(aiPetId), anyDouble(), anyDouble(), anyDouble(), eq(1)))
                .thenReturn(0);

        // When
        boolean result = aiPetService.updatePersonality(aiPetId, 0.01, 0.02, -0.01);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("更新AI性格参数时ID为空应抛出异常")
    void updatePersonality_nullId_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> aiPetService.updatePersonality(null, 0.01, 0.02, -0.01))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("增加AI经验值应成功")
    void addExperience_shouldSucceed() {
        // Given
        Long aiPetId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(aiPetId)
                .level(1)
                .experience(50)
                .version(1)
                .build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet).thenReturn(
                AiPet.builder()
                        .id(aiPetId)
                        .level(2)
                        .experience(150)
                        .version(2)
                        .build()
        );
        when(aiPetMapper.incrementExperienceWithVersion(eq(aiPetId), eq(50), eq(1)))
                .thenReturn(1);

        // When
        boolean result = aiPetService.addExperience(aiPetId, 50);

        // Then
        assertThat(result).isTrue();
        verify(aiPetMapper).incrementExperienceWithVersion(eq(aiPetId), eq(50), eq(1));
    }

    @Test
    @DisplayName("增加AI经验值时乐观锁冲突应返回false")
    void addExperience_optimisticLockConflict_shouldReturnFalse() {
        // Given
        Long aiPetId = 1L;
        AiPet aiPet = AiPet.builder()
                .id(aiPetId)
                .level(1)
                .experience(50)
                .version(1)
                .build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);
        when(aiPetMapper.incrementExperienceWithVersion(eq(aiPetId), eq(50), eq(1)))
                .thenReturn(0);

        // When
        boolean result = aiPetService.addExperience(aiPetId, 50);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("增加AI经验值时经验值小于等于0应抛出异常")
    void addExperience_invalidExperience_shouldThrowException() {
        // When & Then
        assertThatThrownBy(() -> aiPetService.addExperience(1L, 0))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);

        assertThatThrownBy(() -> aiPetService.addExperience(1L, -10))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("检查AI宠物是否属于用户应返回true")
    void isAiPetOwnedByUser_owned_shouldReturnTrue() {
        // Given
        Long aiPetId = 1L;
        Long userId = 1L;
        AiPet aiPet = AiPet.builder().id(aiPetId).userId(userId).build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);

        // When
        boolean result = aiPetService.isAiPetOwnedByUser(aiPetId, userId);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("检查AI宠物是否属于用户不属于应返回false")
    void isAiPetOwnedByUser_notOwned_shouldReturnFalse() {
        // Given
        Long aiPetId = 1L;
        Long userId = 2L;
        AiPet aiPet = AiPet.builder().id(aiPetId).userId(1L).build();

        when(aiPetMapper.selectById(aiPetId)).thenReturn(aiPet);

        // When
        boolean result = aiPetService.isAiPetOwnedByUser(aiPetId, userId);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("检查AI宠物是否属于用户时参数为null应返回false")
    void isAiPetOwnedByUser_nullParams_shouldReturnFalse() {
        // When
        boolean result1 = aiPetService.isAiPetOwnedByUser(null, 1L);
        boolean result2 = aiPetService.isAiPetOwnedByUser(1L, null);
        boolean result3 = aiPetService.isAiPetOwnedByUser(null, null);

        // Then
        assertThat(result1).isFalse();
        assertThat(result2).isFalse();
        assertThat(result3).isFalse();

        verify(aiPetMapper, never()).selectById(any());
    }
}
