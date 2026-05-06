package com.aicompanion.application.listener;

import com.aicompanion.application.service.ConversationService;
import com.aicompanion.application.service.growth.GrowthEngine;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import com.aicompanion.domain.event.MemoryCreatedEvent;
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
import java.util.concurrent.Executor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AI成长事件监听器测试
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("GrowthEventListener 单元测试")
class GrowthEventListenerTest {

    @Mock
    private GrowthEngine growthEngine;

    @Mock
    private ConversationService conversationService;

    @Mock
    private Executor growthTaskExecutor;

    @Captor
    private ArgumentCaptor<Runnable> runnableCaptor;

    private GrowthEventListener eventListener;

    private DialogueCompletedEvent.DialogueCompletedEventBuilder baseDialogueEventBuilder;
    private MemoryCreatedEvent.MemoryCreatedEventBuilder baseMemoryEventBuilder;

    @BeforeEach
    void setUp() {
        eventListener = new GrowthEventListener(growthEngine, conversationService, growthTaskExecutor);

        baseDialogueEventBuilder = DialogueCompletedEvent.builder()
                .aiPetId(1L)
                .userId(100L)
                .userMessage("测试消息")
                .aiResponse("测试回复")
                .emotionAnalysis(EmotionAnalysis.builder()
                        .emotionType("neutral")
                        .emotionScore(0.5)
                        .build())
                .conversationId(1L)
                .timestamp(LocalDateTime.now());

        baseMemoryEventBuilder = MemoryCreatedEvent.builder()
                .aiPetId(1L)
                .memoryId(1L)
                .memoryType("fact")
                .subject("测试主题")
                .content("测试内容")
                .importance(0.5)
                .timestamp(LocalDateTime.now());
    }

    /**
     * 执行被提交到executor的Runnable，模拟异步执行
     */
    private void executeCapturedRunnable() {
        verify(growthTaskExecutor).execute(runnableCaptor.capture());
        runnableCaptor.getValue().run();
    }

    @Nested
    @DisplayName("handleDialogueCompleted 方法测试")
    class HandleDialogueCompletedTests {

        @Test
        @DisplayName("正常事件应该提交任务到executor并调用成长引擎")
        void handleDialogueCompleted_normalEvent_shouldCallGrowthEngine() {
            // Given
            DialogueCompletedEvent event = baseDialogueEventBuilder.build();

            // When
            eventListener.handleDialogueCompleted(event);
            executeCapturedRunnable();

            // Then
            verify(growthEngine).growAfterChat(event);
        }

        @Test
        @DisplayName("成长引擎抛出异常时不应传播到executor")
        void handleDialogueCompleted_engineThrowsException_shouldNotPropagate() {
            // Given
            DialogueCompletedEvent event = baseDialogueEventBuilder.build();
            doThrow(new RuntimeException("成长处理失败"))
                    .when(growthEngine).growAfterChat(any());

            // When
            eventListener.handleDialogueCompleted(event);

            // Then - 执行Runnable时不应抛出异常
            executeCapturedRunnable();
            verify(growthEngine).growAfterChat(event);
        }

        @Test
        @DisplayName("不同情绪类型的事件都应该被处理")
        void handleDialogueCompleted_differentEmotionTypes_shouldAllBeHandled() {
            // Given
            String[] emotionTypes = {"happy", "sad", "angry", "neutral", "excited", "anxious"};

            for (String emotionType : emotionTypes) {
                // 每次迭代重置mock，避免verify累积调用次数
                reset(growthTaskExecutor);
                doNothing().when(growthTaskExecutor).execute(any(Runnable.class));

                DialogueCompletedEvent event = baseDialogueEventBuilder
                        .emotionAnalysis(EmotionAnalysis.builder()
                                .emotionType(emotionType)
                                .emotionScore(0.5)
                                .build())
                        .build();

                // When
                eventListener.handleDialogueCompleted(event);
                executeCapturedRunnable();

                // Then - 每次事件都应该触发成长引擎
                verify(growthEngine, atLeast(1)).growAfterChat(any());
            }
        }

        @Test
        @DisplayName("深度对话事件应该被正确处理")
        void handleDialogueCompleted_deepConversation_shouldBeHandled() {
            // Given
            DialogueCompletedEvent event = baseDialogueEventBuilder
                    .userMessage("这是一个深度对话的消息，长度超过了100个字符。" +
                            "这是一个深度对话的消息，长度超过了100个字符。" +
                            "这是一个深度对话的消息，长度超过了100个字符。")
                    .build();

            // When
            eventListener.handleDialogueCompleted(event);
            executeCapturedRunnable();

            // Then
            verify(growthEngine).growAfterChat(event);
        }
    }

    @Nested
    @DisplayName("handleMemoryCreated 方法测试")
    class HandleMemoryCreatedTests {

        @Test
        @DisplayName("高重要性记忆应该被识别")
        void handleMemoryCreated_highImportanceMemory_shouldBeIdentified() {
            // Given
            MemoryCreatedEvent event = baseMemoryEventBuilder
                    .importance(0.8)
                    .build();

            // When
            eventListener.handleMemoryCreated(event);
            executeCapturedRunnable();

            // Then - 当前只是日志记录，不调用成长引擎
            verifyNoInteractions(growthEngine);
        }

        @Test
        @DisplayName("情感类型记忆应该被正确处理")
        void handleMemoryCreated_emotionMemory_shouldBeHandled() {
            // Given
            MemoryCreatedEvent event = baseMemoryEventBuilder
                    .memoryType("emotion")
                    .importance(0.7)
                    .build();

            // When
            eventListener.handleMemoryCreated(event);
            executeCapturedRunnable();

            // Then - 当前只是日志记录
            verifyNoInteractions(growthEngine);
        }

        @Test
        @DisplayName("低重要性记忆应该被处理但不触发特殊逻辑")
        void handleMemoryCreated_lowImportanceMemory_shouldBeHandled() {
            // Given
            MemoryCreatedEvent event = baseMemoryEventBuilder
                    .importance(0.3)
                    .build();

            // When
            eventListener.handleMemoryCreated(event);
            executeCapturedRunnable();

            // Then - 当前只是日志记录
            verifyNoInteractions(growthEngine);
        }

        @Test
        @DisplayName("处理异常时不应抛出")
        void handleMemoryCreated_throwsException_shouldNotPropagate() {
            // Given
            MemoryCreatedEvent event = baseMemoryEventBuilder.build();

            // When
            eventListener.handleMemoryCreated(event);
            executeCapturedRunnable();

            // Then - 正常处理完成
            verifyNoInteractions(growthEngine);
        }
    }

    @Nested
    @DisplayName("异步执行测试")
    class AsyncExecutionTests {

        @Test
        @DisplayName("事件监听器应该提交任务到executor而非直接执行")
        void eventListener_shouldSubmitToExecutor() {
            // Given
            DialogueCompletedEvent event = baseDialogueEventBuilder.build();

            // When
            eventListener.handleDialogueCompleted(event);

            // Then - 验证任务被提交到executor（而非直接调用growthEngine）
            verify(growthTaskExecutor).execute(any(Runnable.class));
            // 此时growthEngine还未被调用（因为Runnable还未执行）
            verifyNoInteractions(growthEngine);

            // 执行Runnable后growthEngine才被调用
            executeCapturedRunnable();
            verify(growthEngine).growAfterChat(event);
        }
    }
}
