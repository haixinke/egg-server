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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * 系统提示词构建器测试
 *
 * TDD流程: RED → GREEN → REFACTOR
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("系统提示词构建器测试")
class SystemPromptBuilderTest {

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
    @DisplayName("构建基础系统提示词应包含角色定位和对话原则")
    void buildBasePrompt_shouldContainRoleAndPrinciples() {
        // Given
        AiPet aiPet = createTestAiPet("小智", "水");

        // When
        String prompt = promptBuilder.build(aiPet, List.of(), List.of());

        // Then
        assertThat(prompt).isNotNull();
        assertThat(prompt).contains("你是");
        assertThat(prompt).contains("AI情感陪伴");
        assertThat(prompt).contains("温暖");
        assertThat(prompt).contains("幽默");
        assertThat(prompt).contains("深度思考");
    }

    @Test
    @DisplayName("构建提示词应注入AI性格特质")
    void buildPrompt_shouldInjectPersonalityTraits() {
        // Given - 高理性、低共情、中等幽默的AI
        AiPet aiPet = AiPet.builder()
                .name("阿理")
                .mainElement("金")
                .level(5)
                .rationality(0.9).empathy(0.2).humor(0.5)
                .build();

        // When
        String prompt = promptBuilder.build(aiPet, List.of(), List.of());

        // Then
        assertThat(prompt).contains("理性");
        assertThat(prompt).contains("0.9");
        assertThat(prompt).contains("共情");
        assertThat(prompt).contains("0.2");
    }

    @Test
    @DisplayName("构建提示词应包含对话历史")
    void buildPrompt_shouldIncludeConversationHistory() {
        // Given
        AiPet aiPet = createTestAiPet("小智", "木");

        Message userMsg = Message.builder()
                .role(Message.ROLE_USER)
                .content("今天天气真好")
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .build();

        Message aiMsg = Message.builder()
                .role(Message.ROLE_AI)
                .content("是啊，很适合出去走走")
                .createdAt(LocalDateTime.now().minusMinutes(4))
                .build();

        List<Message> history = List.of(userMsg, aiMsg);

        // When
        String prompt = promptBuilder.build(aiPet, history, List.of());

        // Then
        assertThat(prompt).contains("用户：今天天气真好");
        assertThat(prompt).contains("AI：是啊，很适合出去走走");
    }

    @Test
    @DisplayName("构建提示词应包含知识库上下文")
    void buildPrompt_shouldIncludeKnowledgeContext() {
        // Given
        AiPet aiPet = createTestAiPet("小智", "火");

        List<String> knowledge = List.of(
                "用户喜欢户外运动",
                "用户最近在学习心理学"
        );

        // When
        String prompt = promptBuilder.build(aiPet, List.of(), knowledge);

        // Then
        assertThat(prompt).contains("用户喜欢户外运动");
        assertThat(prompt).contains("用户最近在学习心理学");
    }

    @Test
    @DisplayName("提示词应控制在Token限制内")
    void buildPrompt_shouldRespectTokenLimit() {
        // Given
        AiPet aiPet = createTestAiPet("小智", "土");

        // 创建大量历史消息
        List<Message> longHistory = createManyMessages(50);

        // When
        String prompt = promptBuilder.build(aiPet, longHistory, List.of());

        // Then - 估算Token数（约1个汉字=2个Token）
        // 假设限制2500 tokens，约1250个汉字
        assertThat(prompt.length()).isLessThan(2000);
    }

    @Test
    @DisplayName("五行属性应影响AI说话风格")
    void buildPrompt_shouldReflectFiveElementStyle() {
        // Given - 金属性：理性、果断
        AiPet metalAi = createTestAiPet("金金", "金");

        // Given - 水属性：温和、灵活
        AiPet waterAi = createTestAiPet("水水", "水");

        // When
        String metalPrompt = promptBuilder.build(metalAi, List.of(), List.of());
        String waterPrompt = promptBuilder.build(waterAi, List.of(), List.of());

        // Then
        assertThat(metalPrompt).contains("金");
        assertThat(waterPrompt).contains("水");
    }

    // ========== 辅助方法 ==========

    private AiPet createTestAiPet(String name, String element) {
        return AiPet.builder()
                .id(1L)
                .name(name)
                .mainElement(element)
                .level(3)
                .eightChar("甲子乙丑丙寅丁卯")
                .rationality(0.6).empathy(0.7).humor(0.5)
                .build();
    }

    private List<Message> createManyMessages(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> Message.builder()
                        .role(i % 2 == 0 ? Message.ROLE_USER : Message.ROLE_AI)
                        .content("消息" + i)
                        .createdAt(LocalDateTime.now().minusMinutes(count - i))
                        .build())
                .toList();
    }
}
