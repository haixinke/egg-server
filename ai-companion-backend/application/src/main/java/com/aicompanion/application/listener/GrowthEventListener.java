package com.aicompanion.application.listener;

import com.aicompanion.application.service.ConversationService;
import com.aicompanion.application.service.growth.GrowthEngine;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import com.aicompanion.domain.event.MemoryCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.Executor;

/**
 * AI成长事件监听器
 * <p>
 * 监听对话完成事件和记忆创建事件，异步触发AI成长逻辑。
 * 使用 @TransactionalEventListener 确保在原事务提交后执行，
 * 通过手动提交到线程池实现异步执行（避免 @Async 与 @TransactionalEventListener 的冲突）。
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class GrowthEventListener {

    private final GrowthEngine growthEngine;
    private final ConversationService conversationService;
    private final Executor growthTaskExecutor;

    public GrowthEventListener(GrowthEngine growthEngine,
                              ConversationService conversationService,
                              @Qualifier("growthTaskExecutor") Executor growthTaskExecutor) {
        this.growthEngine = growthEngine;
        this.conversationService = conversationService;
        this.growthTaskExecutor = growthTaskExecutor;
    }

    /**
     * 监听对话完成事件，触发AI成长
     * <p>
     * 使用 @TransactionalEventListener 确保在原事务提交后执行，
     * 通过手动提交到线程池实现异步执行，不阻塞主流程。
     * </p>
     * <p>
     * 注意：不能同时使用 @Async 和 @TransactionalEventListener(AFTER_COMMIT)，
     * 因为 @Async 会将方法分派到另一个线程，而该线程没有事务上下文，
     * 导致 AFTER_COMMIT 事件被静默丢弃。
     * </p>
     *
     * @param event 对话完成事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDialogueCompleted(DialogueCompletedEvent event) {
        log.info("接收到对话完成事件: aiPetId={}, userId={}, emotionType={}",
                event.getAiPetId(),
                event.getUserId(),
                event.getEmotionAnalysis() != null ? event.getEmotionAnalysis().getEmotionType() : "unknown");

        growthTaskExecutor.execute(() -> {
            try {
                conversationService.incrementMessageCount(event.getConversationId());
                growthEngine.growAfterChat(event);
                log.info("AI成长处理完成: aiPetId={}", event.getAiPetId());
            } catch (Exception e) {
                log.error("AI成长处理失败: aiPetId={}, userId={}, error={}",
                        event.getAiPetId(),
                        event.getUserId(),
                        e.getMessage(),
                        e);
            }
        });
    }

    /**
     * 监听记忆创建事件（可选，后续迭代）
     * <p>
     * 可以基于新创建的记忆触发特定的成长逻辑
     * </p>
     *
     * @param event 记忆创建事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMemoryCreated(MemoryCreatedEvent event) {
        log.info("接收到记忆创建事件: aiPetId={}, memoryId={}, memoryType={}",
                event.getAiPetId(),
                event.getMemoryId(),
                event.getMemoryType());

        growthTaskExecutor.execute(() -> {
            try {
                // TODO: 实现基于记忆的成长逻辑（后续迭代）
                if (event.isHighImportance()) {
                    log.info("检测到高重要性记忆，考虑触发特殊成长: aiPetId={}, memoryId={}",
                            event.getAiPetId(), event.getMemoryId());
                }
            } catch (Exception e) {
                log.error("记忆事件处理失败: aiPetId={}, memoryId={}, error={}",
                        event.getAiPetId(),
                        event.getMemoryId(),
                        e.getMessage(),
                        e);
            }
        });
    }
}
