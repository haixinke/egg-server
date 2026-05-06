package com.aicompanion.application.listener;

import com.aicompanion.application.service.emotion.EmotionAnalysisCacheService;
import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 异步情绪更新事件监听器测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EmotionUpdateEventListener 单元测试")
class EmotionUpdateEventListenerTest {

    @Mock
    private EmotionAnalyzer hybridEmotionAnalyzer;

    @Mock
    private EmotionAnalysisCacheService emotionCacheService;

    @Mock
    private Executor messageTaskExecutor;

    @Captor
    private ArgumentCaptor<Runnable> runnableCaptor;

    private EmotionUpdateEventListener eventListener;

    private DialogueCompletedEvent.DialogueCompletedEventBuilder baseEventBuilder;

    @BeforeEach
    void setUp() {
        eventListener = new EmotionUpdateEventListener(
                hybridEmotionAnalyzer, emotionCacheService, messageTaskExecutor);

        baseEventBuilder = DialogueCompletedEvent.builder()
                .aiPetId(1L)
                .userId(100L)
                .userMessage("今天心情不太好")
                .aiResponse("发生了什么事？")
                .emotionAnalysis(EmotionAnalysis.builder()
                        .emotionType("neutral")
                        .emotionScore(0.5)
                        .build())
                .conversationId(1L)
                .recentHistory(List.of())
                .timestamp(LocalDateTime.now());
    }

    private void executeCapturedRunnable() {
        verify(messageTaskExecutor).execute(runnableCaptor.capture());
        runnableCaptor.getValue().run();
    }

    @Nested
    @DisplayName("handleDialogueCompleted 方法测试")
    class HandleDialogueCompletedTests {

        @Test
        @DisplayName("正常事件应提交到executor并分析更新情绪缓存")
        void handleDialogueCompleted_normalEvent_shouldAnalyzeAndUpdateCache() {
            // Given
            DialogueCompletedEvent event = baseEventBuilder.build();
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("sad")
                    .emotionScore(0.7)
                    .confidence(0.9)
                    .reason("用户表达了负面情绪")
                    .analyzerType("hybrid")
                    .build();
            when(hybridEmotionAnalyzer.analyze(eq("今天心情不太好"), any())).thenReturn(analysis);

            // When
            eventListener.handleDialogueCompleted(event);
            executeCapturedRunnable();

            // Then
            verify(hybridEmotionAnalyzer).analyze(eq("今天心情不太好"), any());
            verify(emotionCacheService).updateCachedEmotion(eq(1L), eq(analysis));
        }

        @Test
        @DisplayName("分析失败时不应传播异常")
        void handleDialogueCompleted_analysisFails_shouldNotPropagate() {
            // Given
            DialogueCompletedEvent event = baseEventBuilder.build();
            when(hybridEmotionAnalyzer.analyze(any(), any()))
                    .thenThrow(new RuntimeException("LLM调用失败"));

            // When - 执行Runnable时不应抛出异常
            eventListener.handleDialogueCompleted(event);
            executeCapturedRunnable();

            // Then
            verify(hybridEmotionAnalyzer).analyze(any(), any());
            verify(emotionCacheService, never()).updateCachedEmotion(any(), any());
        }

        @Test
        @DisplayName("recentHistory为null时应使用空列表")
        void handleDialogueCompleted_nullHistory_shouldUseEmptyList() {
            // Given
            DialogueCompletedEvent event = baseEventBuilder
                    .recentHistory(null)
                    .build();
            EmotionAnalysis analysis = EmotionAnalysis.builder()
                    .emotionType("neutral")
                    .emotionScore(0.5)
                    .build();
            when(hybridEmotionAnalyzer.analyze(any(), eq(List.of()))).thenReturn(analysis);

            // When
            eventListener.handleDialogueCompleted(event);
            executeCapturedRunnable();

            // Then
            verify(hybridEmotionAnalyzer).analyze(eq("今天心情不太好"), eq(List.of()));
        }

        @Test
        @DisplayName("应提交到executor而非直接执行")
        void handleDialogueCompleted_shouldSubmitToExecutor() {
            // Given
            DialogueCompletedEvent event = baseEventBuilder.build();

            // When
            eventListener.handleDialogueCompleted(event);

            // Then - 任务被提交到executor
            verify(messageTaskExecutor).execute(any(Runnable.class));
            // 此时analyzer还未被调用
            verifyNoInteractions(hybridEmotionAnalyzer);

            // 执行Runnable后才调用
            executeCapturedRunnable();
            verify(hybridEmotionAnalyzer).analyze(any(), any());
        }
    }
}
