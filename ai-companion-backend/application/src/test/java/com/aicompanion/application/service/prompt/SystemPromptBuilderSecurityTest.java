package com.aicompanion.application.service.prompt;

import com.aicompanion.application.service.knowledge.KnowledgeRetrievalService;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 系统提示词构建器安全性测试
 *
 * 测试边缘情况和安全性问题
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("系统提示词构建器安全性测试")
class SystemPromptBuilderSecurityTest {

    @Mock
    private PromptConfig config;

    @Mock
    private KnowledgeRetrievalService knowledgeRetrievalService;

    private SystemPromptBuilderImpl promptBuilder;

    @Test
    @DisplayName("传入null的aiPet应抛出异常")
    void buildWithNullAiPet_shouldThrowException() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        // When & Then
        assertThatThrownBy(() ->
            promptBuilder.build(null, List.of(), List.of())
        ).isInstanceOf(IllegalArgumentException.class)
         .hasMessageContaining("aiPet不能为null");
    }

    @Test
    @DisplayName("传入null的conversationHistory应不抛异常")
    void buildWithNullHistory_shouldHandleGracefully() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        AiPet aiPet = createTestAiPet("测试", "水");

        // When & Then
        assertThat(promptBuilder.build(aiPet, null, List.of())).isNotNull();
    }

    @Test
    @DisplayName("传入null的knowledgeContext应不抛异常")
    void buildWithNullKnowledge_shouldHandleGracefully() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        AiPet aiPet = createTestAiPet("测试", "木");

        // When & Then
        assertThat(promptBuilder.build(aiPet, List.of(), null)).isNotNull();
    }

    @Test
    @DisplayName("五行属性为null应使用默认值")
    void nullMainElement_shouldUseDefaultValue() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        AiPet aiPet = AiPet.builder()
                .name("测试AI")
                .mainElement(null)  // null五行
                .build();

        // When
        String personality = promptBuilder.buildPersonalityDescription(aiPet);

        // Then - 应该使用默认描述而不抛NPE
        assertThat(personality).isNotNull();
        assertThat(personality).contains("平衡");
    }

    @Test
    @DisplayName("五行属性为空字符串应使用默认值")
    void emptyMainElement_shouldUseDefaultValue() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        AiPet aiPet = AiPet.builder()
                .name("测试AI")
                .mainElement("")  // 空字符串
                .build();

        // When
        String personality = promptBuilder.buildPersonalityDescription(aiPet);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality).contains("平衡");
    }

    @Test
    @DisplayName("对话历史中createdAt为null应被过滤")
    void historyWithNullCreatedAt_shouldBeFiltered() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        Message msg1 = Message.builder()
                .role(Message.ROLE_USER)
                .content("消息1")
                .createdAt(LocalDateTime.now())
                .build();

        Message msg2 = Message.builder()
                .role(Message.ROLE_USER)
                .content("消息2")
                .createdAt(null)  // null时间戳
                .build();

        // When
        String history = promptBuilder.buildConversationHistory(List.of(msg1, msg2));

        // Then - 应该只包含有时间的消息
        assertThat(history).contains("消息1");
        assertThat(history).doesNotContain("消息2");
    }

    @Test
    @DisplayName("limitList应返回不可变拷贝")
    void limitList_shouldReturnImmutableCopy() {
        // Given
        config = createTestConfig();
        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);

        List<String> original = java.util.stream.IntStream.range(0, 20)
                .mapToObj(i -> "item" + i)
                .toList();

        // When
        // 通过反射调用private方法进行测试
        try {
            java.lang.reflect.Method method = SystemPromptBuilderImpl.class
                    .getDeclaredMethod("limitList", List.class, int.class);
            method.setAccessible(true);

            @SuppressWarnings("unchecked")
            List<String> result = (List<String>) method.invoke(promptBuilder, original, 10);

            // Then - 返回的列表应该是不可变的
            assertThatThrownBy(() -> result.add("new item"))
                    .isInstanceOf(UnsupportedOperationException.class);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ========== 辅助方法 ==========

    private PromptConfig createTestConfig() {
        PromptConfig cfg = new PromptConfig();
        cfg.setMaxTokens(2500);
        cfg.setDefaultHistoryCount(10);
        cfg.setDefaultKnowledgeCount(3);
        cfg.setChineseCharToTokenRatio(2.0);
        cfg.setEnglishWordToTokenRatio(1.3);
        cfg.setTruncateReserveRatio(0.9);
        return cfg;
    }

    private AiPet createTestAiPet(String name, String element) {
        return AiPet.builder()
                .name(name)
                .mainElement(element)
                .level(3)
                .rationality(0.6).empathy(0.7).humor(0.5)
                .build();
    }
}
