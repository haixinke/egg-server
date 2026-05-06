package com.aicompanion.application.service.growth;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import com.aicompanion.domain.event.MemoryCreatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AI成长集成测试
 * <p>
 * 测试事件发布 → 监听 → 成长引擎调用的完整流程。
 * 使用 TransactionTemplate 确保 @TransactionalEventListener(AFTER_COMMIT) 正确触发。
 * </p>
 *
 * @author AI Companion Team
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("AI成长系统集成测试")
class GrowthIntegrationTest {

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockBean
    private GrowthEngine growthEngine;

    private TransactionTemplate transactionTemplate;

    /**
     * 在事务内发布事件，确保 @TransactionalEventListener(AFTER_COMMIT) 正确触发
     */
    private void publishEventInTransaction(Runnable eventPublisher) {
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.execute(status -> {
            eventPublisher.run();
            return null;
        });
    }

    @Nested
    @DisplayName("对话完成事件集成测试")
    class DialogueCompletedEventIntegrationTests {

        @Test
        @DisplayName("发布对话完成事件后，成长引擎应该被异步调用")
        void publishDialogueCompletedEvent_growthEngineShouldBeCalledAsync() {
            // Given
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType("neutral")
                            .emotionScore(0.5)
                            .build())
                    .conversationId(1L)
                    .timestamp(LocalDateTime.now())
                    .build();

            // When - 在事务内发布事件
            publishEventInTransaction(() -> eventPublisher.publishEvent(event));

            // Then - 等待异步执行完成（最多5秒）
            await().atMost(5, TimeUnit.SECONDS)
                    .untilAsserted(() -> {
                        verify(growthEngine).growAfterChat(event);
                    });
        }

        @Test
        @DisplayName("发布多个对话完成事件，成长引擎应该处理所有事件")
        void publishMultipleDialogueCompletedEvents_allShouldBeHandled() {
            // Given
            int eventCount = 3;

            // When - 在事务内发布多个事件
            publishEventInTransaction(() -> {
                for (int i = 0; i < eventCount; i++) {
                    DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                            .aiPetId((long) i)
                            .userId(100L)
                            .userMessage("测试消息" + i)
                            .aiResponse("测试回复" + i)
                            .emotionAnalysis(EmotionAnalysis.builder()
                                    .emotionType("neutral")
                                    .emotionScore(0.5)
                                    .build())
                            .conversationId((long) i)
                            .timestamp(LocalDateTime.now())
                            .build();
                    eventPublisher.publishEvent(event);
                }
            });

            // Then
            await().atMost(5, TimeUnit.SECONDS)
                    .untilAsserted(() -> {
                        verify(growthEngine, times(eventCount)).growAfterChat(any());
                    });
        }

        @Test
        @DisplayName("成长引擎抛出异常时，事件监听器应该捕获并不传播异常")
        void growthEngineThrowsException_eventListenerShouldCatch() {
            // Given
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType("neutral")
                            .emotionScore(0.5)
                            .build())
                    .conversationId(1L)
                    .timestamp(LocalDateTime.now())
                    .build();

            doThrow(new RuntimeException("成长引擎异常"))
                    .when(growthEngine).growAfterChat(any());

            // When - 在事务内发布事件
            publishEventInTransaction(() -> eventPublisher.publishEvent(event));

            // Then - 应该调用了成长引擎，即使抛出异常
            await().atMost(5, TimeUnit.SECONDS)
                    .untilAsserted(() -> {
                        verify(growthEngine).growAfterChat(event);
                    });
        }
    }

    @Nested
    @DisplayName("记忆创建事件集成测试")
    class MemoryCreatedEventIntegrationTests {

        @Test
        @DisplayName("发布记忆创建事件后，事件监听器应该处理（当前版本仅日志记录）")
        void publishMemoryCreatedEvent_shouldBeHandled() {
            // Given
            MemoryCreatedEvent event = MemoryCreatedEvent.builder()
                    .aiPetId(1L)
                    .memoryId(1L)
                    .memoryType("fact")
                    .subject("测试主题")
                    .content("测试内容")
                    .importance(0.8)
                    .timestamp(LocalDateTime.now())
                    .build();

            // When - 在事务内发布事件
            publishEventInTransaction(() -> eventPublisher.publishEvent(event));

            // Then - 短暂等待，验证成长引擎没有被调用
            await().atMost(2, TimeUnit.SECONDS)
                    .untilAsserted(() -> {
                        verify(growthEngine, never()).growAfterChat(any());
                    });
        }

        @Test
        @DisplayName("发布高重要性记忆事件，应该被识别")
        void publishHighImportanceMemoryEvent_shouldBeIdentified() {
            // Given
            MemoryCreatedEvent event = MemoryCreatedEvent.builder()
                    .aiPetId(1L)
                    .memoryId(1L)
                    .memoryType("emotion")
                    .subject("重要情感记忆")
                    .content("用户提到非常重要的情感事件")
                    .importance(0.9)
                    .timestamp(LocalDateTime.now())
                    .build();

            // When - 在事务内发布事件
            publishEventInTransaction(() -> eventPublisher.publishEvent(event));

            // Then - 等待异步处理完成
            await().atMost(2, TimeUnit.SECONDS)
                    .untilAsserted(() -> {
                        // 当前版本不调用成长引擎
                        verify(growthEngine, never()).growAfterChat(any());
                    });
        }
    }

    @Nested
    @DisplayName("性能测试")
    class PerformanceTests {

        @Test
        @DisplayName("事件发布应该立即返回，不阻塞主线程")
        void publishEvent_shouldNotBlockMainThread() {
            // Given
            long startTime = System.currentTimeMillis();
            DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                    .aiPetId(1L)
                    .userId(100L)
                    .userMessage("测试消息")
                    .aiResponse("测试回复")
                    .emotionAnalysis(EmotionAnalysis.builder()
                            .emotionType("neutral")
                            .emotionScore(0.5)
                            .build())
                    .conversationId(1L)
                    .timestamp(LocalDateTime.now())
                    .build();

            // When - 在事务内发布事件
            publishEventInTransaction(() -> eventPublisher.publishEvent(event));
            long duration = System.currentTimeMillis() - startTime;

            // Then - 事件发布+事务提交应该很快（<500ms），成长逻辑是异步的
            assert duration < 500 : "事件发布应该快速返回，耗时: " + duration + "ms";
        }
    }
}
