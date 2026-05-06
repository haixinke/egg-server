package com.aicompanion.application.service.prompt;

import com.aicompanion.application.service.knowledge.KnowledgeRetrievalService;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Knowledge;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * SystemPromptBuilder 知识上下文集成测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("SystemPromptBuilder 知识上下文测试")
class SystemPromptBuilderKnowledgeTest {

    @Mock
    private PromptConfig config;

    @Mock
    private KnowledgeRetrievalService knowledgeRetrievalService;

    private SystemPromptBuilderImpl promptBuilder;

    @BeforeEach
    void setUp() {
        // 配置默认值
        when(config.getMaxTokens()).thenReturn(4000);
        when(config.getDefaultKnowledgeCount()).thenReturn(5);
        when(config.getDefaultHistoryCount()).thenReturn(10);
        when(config.getChineseCharToTokenRatio()).thenReturn(1.5);
        when(config.getEnglishWordToTokenRatio()).thenReturn(1.3);
        when(config.getTruncateReserveRatio()).thenReturn(0.9);

        promptBuilder = new SystemPromptBuilderImpl(config, knowledgeRetrievalService, new ObjectMapper(), null);
    }

    @Test
    @DisplayName("构建知识上下文 - 成功")
    void buildKnowledgeContext_success() {
        // 准备测试数据
        List<Knowledge> mockKnowledge = List.of(
            Knowledge.builder()
                .id(1L)
                .category("psychology")
                .title("同理心倾听")
                .content("同理心倾听是一种重要的沟通技巧...")
                .build(),
            Knowledge.builder()
                .id(2L)
                .category("philosophy")
                .title("正念冥想")
                .content("正念是一种专注于当下的实践...")
                .build()
        );

        when(knowledgeRetrievalService.searchByVector("我感到很焦虑", 3))
            .thenReturn(mockKnowledge);

        // 执行
        String result = promptBuilder.buildKnowledgeContext("我感到很焦虑", 3);

        // 验证
        assertThat(result).isNotEmpty();
        assertThat(result).contains("## 相关知识");
        assertThat(result).contains("情感心理学");
        assertThat(result).contains("同理心倾听");
        assertThat(result).contains("生活哲学");
        assertThat(result).contains("正念冥想");

        verify(knowledgeRetrievalService).searchByVector("我感到很焦虑", 3);
    }

    @Test
    @DisplayName("构建知识上下文 - 默认topK")
    void buildKnowledgeContext_defaultTopK() {
        List<Knowledge> mockKnowledge = List.of(
            Knowledge.builder()
                .id(1L)
                .category("psychology")
                .title("测试")
                .content("内容")
                .build()
        );

        when(knowledgeRetrievalService.searchByVector(anyString(), eq(3)))
            .thenReturn(mockKnowledge);

        // 执行（不指定topK）
        String result = promptBuilder.buildKnowledgeContext("测试消息");

        // 验证
        assertThat(result).isNotEmpty();
        verify(knowledgeRetrievalService).searchByVector("测试消息", 3);
    }

    @Test
    @DisplayName("构建知识上下文 - 空消息")
    void buildKnowledgeContext_emptyMessage() {
        // 执行
        String result = promptBuilder.buildKnowledgeContext("");

        // 验证
        assertThat(result).isEmpty();
        verify(knowledgeRetrievalService, never()).searchByVector(anyString(), anyInt());
    }

    @Test
    @DisplayName("构建知识上下文 - null消息")
    void buildKnowledgeContext_nullMessage() {
        // 执行
        String result = promptBuilder.buildKnowledgeContext((String) null);

        // 验证
        assertThat(result).isEmpty();
        verify(knowledgeRetrievalService, never()).searchByVector(anyString(), anyInt());
    }

    @Test
    @DisplayName("构建知识上下文 - 无检索结果")
    void buildKnowledgeContext_noResults() {
        when(knowledgeRetrievalService.searchByVector(anyString(), anyInt()))
            .thenReturn(List.of());

        // 执行
        String result = promptBuilder.buildKnowledgeContext("测试消息", 3);

        // 验证
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("构建知识上下文 - 检索失败")
    void buildKnowledgeContext_retrievalFailed() {
        when(knowledgeRetrievalService.searchByVector(anyString(), anyInt()))
            .thenThrow(new RuntimeException("检索失败"));

        // 执行
        String result = promptBuilder.buildKnowledgeContext("测试消息", 3);

        // 验证：失败时返回空字符串，不抛出异常
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("构建知识上下文 - 类别标签映射")
    void buildKnowledgeContext_categoryLabels() {
        List<Knowledge> mockKnowledge = List.of(
            Knowledge.builder()
                .id(1L)
                .category("psychology")
                .title("心理学知识")
                .content("内容1")
                .build(),
            Knowledge.builder()
                .id(2L)
                .category("philosophy")
                .title("哲学知识")
                .content("内容2")
                .build(),
            Knowledge.builder()
                .id(3L)
                .category("bazi")
                .title("八字知识")
                .content("内容3")
                .build()
        );

        when(knowledgeRetrievalService.searchByVector(anyString(), anyInt()))
            .thenReturn(mockKnowledge);

        // 执行
        String result = promptBuilder.buildKnowledgeContext("测试", 3);

        // 验证类别标签
        assertThat(result).contains("情感心理学");
        assertThat(result).contains("生活哲学");
        assertThat(result).contains("八字五行");
    }

    @Test
    @DisplayName("构建知识上下文 - 未知类别")
    void buildKnowledgeContext_unknownCategory() {
        List<Knowledge> mockKnowledge = List.of(
            Knowledge.builder()
                .id(1L)
                .category("unknown")
                .title("未知类别")
                .content("内容")
                .build()
        );

        when(knowledgeRetrievalService.searchByVector(anyString(), anyInt()))
            .thenReturn(mockKnowledge);

        // 执行
        String result = promptBuilder.buildKnowledgeContext("测试", 3);

        // 验证：未知类别使用原始值
        assertThat(result).contains("unknown");
    }

    @Test
    @DisplayName("构建知识上下文 - 格式验证")
    void buildKnowledgeContext_formatVerification() {
        List<Knowledge> mockKnowledge = List.of(
            Knowledge.builder()
                .id(1L)
                .category("psychology")
                .title("同理心")
                .content("内容A")
                .build(),
            Knowledge.builder()
                .id(2L)
                .category("philosophy")
                .title("正念")
                .content("内容B")
                .build()
        );

        when(knowledgeRetrievalService.searchByVector(anyString(), anyInt()))
            .thenReturn(mockKnowledge);

        // 执行
        String result = promptBuilder.buildKnowledgeContext("测试", 2);

        // 验证格式
        assertThat(result).startsWith("## 相关知识\n\n");
        assertThat(result).contains("1. [情感心理学] 同理心: 内容A\n");
        assertThat(result).contains("2. [生活哲学] 正念: 内容B\n");
        assertThat(result).endsWith("\n");
    }
}
