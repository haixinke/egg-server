package com.aicompanion.application.service.prompt;

import com.aicompanion.application.service.knowledge.KnowledgeRetrievalService;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * 系统提示词构建器边缘场景测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("系统提示词构建器边缘场景测试")
class SystemPromptBuilderEdgeCaseTest {

    @Mock
    private PromptConfig config;

    @Mock
    private KnowledgeRetrievalService knowledgeRetrievalService;

    private SystemPromptBuilderImpl promptBuilder;

    @BeforeEach
    void setUp() {
        when(config.getMaxTokens()).thenReturn(4000);
        when(config.getDefaultKnowledgeCount()).thenReturn(5);
        when(config.getDefaultHistoryCount()).thenReturn(10);
        when(config.getChineseCharToTokenRatio()).thenReturn(1.5);
        when(config.getEnglishWordToTokenRatio()).thenReturn(1.3);
        when(config.getTruncateReserveRatio()).thenReturn(0.9);

        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);
    }

    @Test
    @DisplayName("空历史和空知识应返回基础提示词")
    void buildWithEmptyHistoryAndKnowledge_shouldReturnBasePrompt() {
        // Given
        AiPet aiPet = createTestAiPet("测试AI", "木");

        // When
        String prompt = promptBuilder.build(aiPet, Collections.emptyList(), Collections.emptyList());

        // Then
        assertThat(prompt).isNotNull();
        assertThat(prompt).contains("角色定位");
        assertThat(prompt).contains("AI性格特质");
    }

    @Test
    @DisplayName("所有五行属性都应有不同描述")
    void allFiveElements_shouldHaveDifferentDescriptions() {
        // Given
        AiPet metal = createTestAiPet("金", "金");
        AiPet wood = createTestAiPet("木", "木");
        AiPet water = createTestAiPet("水", "水");
        AiPet fire = createTestAiPet("火", "火");
        AiPet earth = createTestAiPet("土", "土");

        // When
        String metalPrompt = promptBuilder.buildPersonalityDescription(metal);
        String woodPrompt = promptBuilder.buildPersonalityDescription(wood);
        String waterPrompt = promptBuilder.buildPersonalityDescription(water);
        String firePrompt = promptBuilder.buildPersonalityDescription(fire);
        String earthPrompt = promptBuilder.buildPersonalityDescription(earth);

        // Then - 每种五行都应有独特的描述
        assertThat(metalPrompt).contains("理性");
        assertThat(woodPrompt).contains("仁慈");
        assertThat(waterPrompt).contains("智慧");
        assertThat(firePrompt).contains("热情");
        assertThat(earthPrompt).contains("稳重");
    }

    @Test
    @DisplayName("极值性格参数应正确处理")
    void extremePersonalityValues_shouldBeHandledCorrectly() {
        // Given - 全1.0（最强）
        AiPet maxAi = AiPet.builder()
                .name("极致AI")
                .mainElement("金")
                .level(10)
                .rationality(1.0).empathy(1.0).humor(1.0)
                .build();

        // Given - 全0.0（最弱）
        AiPet minAi = AiPet.builder()
                .name("平淡AI")
                .mainElement("木")
                .level(1)
                .rationality(0.0).empathy(0.0).humor(0.0)
                .build();

        // When
        String maxPrompt = promptBuilder.buildPersonalityDescription(maxAi);
        String minPrompt = promptBuilder.buildPersonalityDescription(minAi);

        // Then
        assertThat(maxPrompt).contains("100%");
        assertThat(minPrompt).contains("0%");
    }

    @Test
    @DisplayName("消息历史应按时间正序排列")
    void conversationHistory_shouldBeInChronologicalOrder() {
        // Given
        Message msg1 = Message.builder()
                .role(Message.ROLE_USER)
                .content("第一条")
                .createdAt(LocalDateTime.of(2026, 3, 24, 10, 0))
                .build();

        Message msg2 = Message.builder()
                .role(Message.ROLE_AI)
                .content("第二条")
                .createdAt(LocalDateTime.of(2026, 3, 24, 10, 1))
                .build();

        Message msg3 = Message.builder()
                .role(Message.ROLE_USER)
                .content("第三条")
                .createdAt(LocalDateTime.of(2026, 3, 24, 10, 2))
                .build();

        List<Message> history = List.of(msg3, msg1, msg2); // 乱序传入

        // When
        String result = promptBuilder.buildConversationHistory(history);

        // Then - 应该按时间正序
        int userIndex1 = result.indexOf("第一条");
        int aiIndex = result.indexOf("第二条");
        int userIndex2 = result.indexOf("第三条");

        assertThat(userIndex1).isLessThan(aiIndex);
        assertThat(aiIndex).isLessThan(userIndex2);
    }

    @Test
    @DisplayName("Token估算应准确")
    void tokenEstimation_shouldBeAccurate() {
        // Given - 100个汉字约200 tokens
        String chineseText = "中".repeat(100);

        // Given - 100个英文单词约130 tokens
        String englishText = "word ".repeat(100);

        // When
        int chineseTokens = promptBuilder.estimateTokens(chineseText);
        int englishTokens = promptBuilder.estimateTokens(englishText);

        // Then - 允许20%误差
        assertThat(chineseTokens).isBetween(160, 240);
        assertThat(englishTokens).isBetween(100, 160);
    }

    @Test
    @DisplayName("AI等级应体现在提示词中")
    void aiLevel_shouldBeReflectedInPrompt() {
        // Given
        AiPet level1 = createTestAiPet("新手AI", "水");
        level1.setLevel(1);
        level1.setExperience(0);

        AiPet level10 = createTestAiPet("高级AI", "火");
        level10.setLevel(10);
        level10.setExperience(900);

        // When
        String level1Prompt = promptBuilder.buildPersonalityDescription(level1);
        String level10Prompt = promptBuilder.buildPersonalityDescription(level10);

        // Then
        assertThat(level1Prompt).contains("**等级**：1");
        assertThat(level10Prompt).contains("**等级**：10");
    }

    @Test
    @DisplayName("八字信息应包含在提示词中")
    void eightChar_shouldBeIncludedInPrompt() {
        // Given
        AiPet aiPet = createTestAiPet("八字AI", "土");
        aiPet.setEightChar("甲子乙丑丙寅丁卯");

        // When
        String prompt = promptBuilder.buildPersonalityDescription(aiPet);

        // Then
        assertThat(prompt).contains("八字命理");
        assertThat(prompt).contains("甲子乙丑丙寅丁卯");
    }

    @Test
    @DisplayName("历史消息数量超过限制应被截断")
    void historyExceedingLimit_shouldBeTruncated() {
        // Given
        AiPet aiPet = createTestAiPet("测试AI", "木");

        // 创建20条消息（超过默认的10条限制）
        List<Message> longHistory = java.util.stream.IntStream.range(0, 20)
                .mapToObj(i -> Message.builder()
                        .role(i % 2 == 0 ? Message.ROLE_USER : Message.ROLE_AI)
                        .content("消息" + i)
                        .createdAt(LocalDateTime.now().minusMinutes(20 - i))
                        .build())
                .toList();

        // When
        String prompt = promptBuilder.build(aiPet, longHistory, Collections.emptyList());

        // Then - 应该只包含最新的10条
        assertThat(prompt).contains("消息19");
        assertThat(prompt).doesNotContain("消息0"); // 最早的消息应该被截断
    }

    @Test
    @DisplayName("知识库数量超过限制应被截断")
    void knowledgeExceedingLimit_shouldBeTruncated() {
        // Given
        AiPet aiPet = createTestAiPet("测试AI", "火");

        List<String> knowledge = java.util.stream.IntStream.range(0, 10)
                .mapToObj(i -> "知识点" + i)
                .toList();

        // When
        String prompt = promptBuilder.build(aiPet, Collections.emptyList(), knowledge);

        // Then - 应该只包含前3条（默认限制）
        assertThat(prompt).contains("知识点0");
        assertThat(prompt).contains("知识点1");
        assertThat(prompt).contains("知识点2");
        assertThat(prompt).doesNotContain("知识点3"); // 超过限制的应该被截断
    }

    @Test
    @DisplayName("提示词长度超限应被截断")
    void promptTooLong_shouldBeTruncated() {
        // Given
        AiPet aiPet = createTestAiPet("测试AI", "水");

        // 创建超长历史（应该超过2500 tokens）
        List<Message> hugeHistory = java.util.stream.IntStream.range(0, 100)
                .mapToObj(i -> Message.builder()
                        .role(Message.ROLE_USER)
                        .content("这是一条非常非常长的消息内容" +
                                "重复很多次以确保超过Token限制" +
                                "ABCDE".repeat(20))
                        .createdAt(LocalDateTime.now().minusMinutes(100 - i))
                        .build())
                .toList();

        // When
        String prompt = promptBuilder.build(aiPet, hugeHistory, Collections.emptyList());

        // Then - 应该被截断在合理范围内
        int estimatedTokens = promptBuilder.estimateTokens(prompt);
        assertThat(estimatedTokens).isLessThanOrEqualTo(promptBuilder.getMaxTokens());
    }

    // ========== 辅助方法 ==========

    private AiPet createTestAiPet(String name, String element) {
        return AiPet.builder()
                .id(1L)
                .name(name)
                .mainElement(element)
                .level(3)
                .rationality(0.6).empathy(0.7).humor(0.5)
                .build();
    }
}
