package com.aicompanion.application.service.memory;

import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.application.service.memory.extraction.MemoryExtractionException;
import com.aicompanion.application.service.memory.extraction.MemoryExtractor;
import com.aicompanion.application.service.memory.retrieval.MemoryRetrievalService;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import com.aicompanion.infrastructure.mapper.MemoryMapper;
import com.aicompanion.infrastructure.mapper.MemoryRelationMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * MemoryServiceImpl 单元测试
 *
 * 重点验证批量向量嵌入的数量校验和异常处理
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemoryServiceImpl 单元测试")
class MemoryServiceImplTest {

    @Mock
    private MemoryExtractor memoryExtractor;

    @Mock
    private MemoryRetrievalService retrievalService;

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private MemoryMapper memoryMapper;

    @Mock
    private MemoryRelationMapper relationMapper;

    @Mock
    private MeterRegistry meterRegistry;

    private MemoryServiceImpl memoryService;

    @BeforeEach
    void setUp() {
        // 使用 Spy 避免真实 MeterRegistry 注册
        MeterRegistry realRegistry = io.micrometer.core.instrument.Metrics.globalRegistry;
        memoryService = new MemoryServiceImpl(
                memoryExtractor, retrievalService, embeddingService,
                memoryMapper, relationMapper, realRegistry
        );
    }

    private Memory createMemory(int index) {
        return Memory.builder()
                .aiPetId(1L)
                .subject("记忆" + index)
                .content("这是第" + index + "条记忆内容")
                .memoryType("fact")
                .importance(0.5 + index * 0.1)
                .build();
    }

    @Nested
    @DisplayName("批量向量嵌入测试")
    class BatchEmbeddingTests {

        @Test
        @DisplayName("embedBatch返回数量与记忆数量一致时，正常保存所有记忆")
        void extractAndSaveMemories_embeddingCountMatches_savesAll() throws MemoryExtractionException, EmbeddingException {
            // Given
            List<Memory> memories = List.of(createMemory(1), createMemory(2), createMemory(3));
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(memories);
            float[][] embeddings = {
                    new float[1024], new float[1024], new float[1024]
            };
            when(embeddingService.embedBatch(any(String[].class))).thenReturn(embeddings);
            when(memoryExtractor.extractRelations(any(), any())).thenReturn(List.of());

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "用户消息", "AI回复");

            // Then
            verify(memoryMapper, times(3)).insert(any(Memory.class));
        }

        @Test
        @DisplayName("embedBatch返回数量少于记忆数量时，跳过所有记忆不保存")
        void extractAndSaveMemories_embeddingCountMismatch_skipsAll() throws MemoryExtractionException, EmbeddingException {
            // Given
            List<Memory> memories = List.of(createMemory(1), createMemory(2), createMemory(3));
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(memories);
            // 返回1条，但请求了3条
            float[][] embeddings = { new float[1024] };
            when(embeddingService.embedBatch(any(String[].class))).thenReturn(embeddings);

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "用户消息", "AI回复");

            // Then
            verify(memoryMapper, never()).insert(any(Memory.class));
        }

        @Test
        @DisplayName("embedBatch返回空数组时，跳过所有记忆不保存")
        void extractAndSaveMemories_emptyEmbeddings_skipsAll() throws MemoryExtractionException, EmbeddingException {
            // Given
            List<Memory> memories = List.of(createMemory(1), createMemory(2));
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(memories);
            when(embeddingService.embedBatch(any(String[].class))).thenReturn(new float[0][]);

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "用户消息", "AI回复");

            // Then
            verify(memoryMapper, never()).insert(any(Memory.class));
        }

        @Test
        @DisplayName("embedBatch抛出异常时，跳过所有记忆不保存")
        void extractAndSaveMemories_embeddingFails_skipsAll() throws MemoryExtractionException, EmbeddingException {
            // Given
            List<Memory> memories = List.of(createMemory(1));
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(memories);
            when(embeddingService.embedBatch(any(String[].class)))
                    .thenThrow(EmbeddingException.apiError("API调用失败"));

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "用户消息", "AI回复");

            // Then — 不应抛出，而是跳过
            verify(memoryMapper, never()).insert(any(Memory.class));
        }

        @Test
        @DisplayName("单条记忆正常保存")
        void extractAndSaveMemories_singleMemory_savesCorrectly() throws MemoryExtractionException, EmbeddingException {
            // Given
            Memory memory = createMemory(1);
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of(memory));
            float[][] embeddings = { new float[1024] };
            when(embeddingService.embedBatch(any(String[].class))).thenReturn(embeddings);
            when(memoryExtractor.extractRelations(any(), any())).thenReturn(List.of());

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "用户消息", "AI回复");

            // Then
            ArgumentCaptor<Memory> captor = ArgumentCaptor.forClass(Memory.class);
            verify(memoryMapper).insert(captor.capture());
            Memory saved = captor.getValue();
            assertThat(saved.getVectorEmbedding()).isNotNull();
            assertThat(saved.getVectorEmbedding()).hasSize(1024);
            assertThat(saved.getConversationId()).isEqualTo(10L);
        }

        @Test
        @DisplayName("embedBatch传入的文本数组与记忆内容一一对应")
        void extractAndSaveMemories_batchTextsMatchMemoryContents() throws MemoryExtractionException, EmbeddingException {
            // Given
            List<Memory> memories = List.of(
                    Memory.builder().aiPetId(1L).content("内容A").build(),
                    Memory.builder().aiPetId(1L).content("内容B").build()
            );
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(memories);
            float[][] embeddings = { new float[1024], new float[1024] };
            when(embeddingService.embedBatch(any(String[].class))).thenReturn(embeddings);
            when(memoryExtractor.extractRelations(any(), any())).thenReturn(List.of());

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "消息", "回复");

            // Then
            ArgumentCaptor<String[]> captor = ArgumentCaptor.forClass(String[].class);
            verify(embeddingService).embedBatch(captor.capture());
            String[] texts = captor.getValue();
            assertThat(texts).containsExactly("内容A", "内容B");
        }
    }

    @Nested
    @DisplayName("无记忆提取结果测试")
    class NoMemoryTests {

        @Test
        @DisplayName("LLM未提取到记忆时，不调用embedBatch")
        void extractAndSaveMemories_noMemories_noEmbeddingCall() throws MemoryExtractionException {
            // Given
            when(memoryExtractor.extractMemories(any(), anyString(), anyString()))
                    .thenReturn(List.of());

            // When
            memoryService.extractAndSaveMemories(1L, 10L, "今天天气不错", "是的");

            // Then
            verify(embeddingService, never()).embedBatch(any());
            verify(memoryMapper, never()).insert(any());
        }
    }
}
