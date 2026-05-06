package com.aicompanion.application.service.memory;

import com.aicompanion.application.service.memory.extraction.HybridMemoryExtractor;
import com.aicompanion.application.service.memory.extraction.LLMAssistedExtractor;
import com.aicompanion.application.service.memory.extraction.MemoryExtractionException;
import com.aicompanion.domain.entity.Memory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * HybridMemoryExtractor 单元测试
 *
 * 验证移除 llmThreshold 后，短消息也能触发 LLM 提取
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("HybridMemoryExtractor 单元测试")
class HybridMemoryExtractorTest {

    @Mock
    private LLMAssistedExtractor llmAssistedExtractor;

    private HybridMemoryExtractor extractor;

    @BeforeEach
    void setUp() {
        extractor = new HybridMemoryExtractor(llmAssistedExtractor);
        ReflectionTestUtils.setField(extractor, "maxMemoriesPerTurn", 5);
    }

    @Nested
    @DisplayName("移除llmThreshold后 - 短消息也应触发LLM提取")
    class ShortMessageTests {

        @Test
        @DisplayName("4字消息'我叫张三'应触发LLM提取")
        void extractMemories_4charMessage_shouldCallLLM() throws MemoryExtractionException {
            // Given
            when(llmAssistedExtractor.isAvailable()).thenReturn(true);
            Memory memory = Memory.builder()
                    .aiPetId(1L).subject("用户姓名").content("用户叫张三")
                    .memoryType("fact").importance(0.8).build();
            when(llmAssistedExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of(memory));

            // When
            List<Memory> result = extractor.extractMemories(1L, "我叫张三", "你好张三！");

            // Then
            verify(llmAssistedExtractor).extractMemories(any(), eq("我叫张三"), anyString());
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getSubject()).isEqualTo("用户姓名");
        }

        @Test
        @DisplayName("6字消息'我失恋了'应触发LLM提取")
        void extractMemories_6charMessage_shouldCallLLM() throws MemoryExtractionException {
            // Given
            when(llmAssistedExtractor.isAvailable()).thenReturn(true);
            Memory memory = Memory.builder()
                    .aiPetId(1L).subject("失恋").content("用户失恋了，情绪低落")
                    .memoryType("emotion").importance(0.9).build();
            when(llmAssistedExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of(memory));

            // When
            List<Memory> result = extractor.extractMemories(1L, "我失恋了", "很抱歉听到这个消息");

            // Then
            verify(llmAssistedExtractor).extractMemories(any(), eq("我失恋了"), anyString());
            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("10字消息也应触发LLM提取")
        void extractMemories_10charMessage_shouldCallLLM() throws MemoryExtractionException {
            // Given
            when(llmAssistedExtractor.isAvailable()).thenReturn(true);
            when(llmAssistedExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of());

            // When
            extractor.extractMemories(1L, "我今天升职了", "恭喜你！");

            // Then
            verify(llmAssistedExtractor).extractMemories(any(), eq("我今天升职了"), anyString());
        }

        @Test
        @DisplayName("长消息正常触发LLM提取")
        void extractMemories_longMessage_shouldCallLLM() throws MemoryExtractionException {
            // Given
            when(llmAssistedExtractor.isAvailable()).thenReturn(true);
            String longMsg = "我今天和老板谈了涨工资的事情，他让我先梳理一下手头的工作成果";
            when(llmAssistedExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of());

            // When
            extractor.extractMemories(1L, longMsg, "好的");

            // Then
            verify(llmAssistedExtractor).extractMemories(any(), eq(longMsg), anyString());
        }
    }

    @Nested
    @DisplayName("边界条件测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("空消息返回空列表，不调用LLM")
        void extractMemories_emptyMessage_returnsEmpty() throws MemoryExtractionException {
            List<Memory> result = extractor.extractMemories(1L, "", "回复");

            assertThat(result).isEmpty();
            verify(llmAssistedExtractor, never()).extractMemories(any(), any(), any());
        }

        @Test
        @DisplayName("null消息返回空列表，不调用LLM")
        void extractMemories_nullMessage_returnsEmpty() throws MemoryExtractionException {
            List<Memory> result = extractor.extractMemories(1L, null, "回复");

            assertThat(result).isEmpty();
            verify(llmAssistedExtractor, never()).extractMemories(any(), any(), any());
        }

        @Test
        @DisplayName("纯空格消息返回空列表")
        void extractMemories_blankMessage_returnsEmpty() throws MemoryExtractionException {
            List<Memory> result = extractor.extractMemories(1L, "   ", "回复");

            assertThat(result).isEmpty();
            verify(llmAssistedExtractor, never()).extractMemories(any(), any(), any());
        }

        @Test
        @DisplayName("LLM不可用时返回空列表，不调用提取")
        void extractMemories_llmUnavailable_returnsEmpty() throws MemoryExtractionException {
            when(llmAssistedExtractor.isAvailable()).thenReturn(false);

            List<Memory> result = extractor.extractMemories(1L, "我叫张三", "你好");

            assertThat(result).isEmpty();
            verify(llmAssistedExtractor, never()).extractMemories(any(), any(), any());
        }

        @Test
        @DisplayName("提取数量超过maxMemoriesPerTurn时截断")
        void extractMemories_exceedsMax_shouldTruncate() throws MemoryExtractionException {
            // Given
            when(llmAssistedExtractor.isAvailable()).thenReturn(true);
            List<Memory> manyMemories = java.util.stream.IntStream.range(0, 8)
                    .mapToObj(i -> Memory.builder()
                            .aiPetId(1L).subject("记忆" + i).content("内容" + i)
                            .memoryType("fact").importance(0.5).build())
                    .toList();
            when(llmAssistedExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(manyMemories);

            // When
            List<Memory> result = extractor.extractMemories(1L, "一段很长的消息", "回复");

            // Then
            assertThat(result).hasSize(5);
        }
    }
}
