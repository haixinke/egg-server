package com.aicompanion.application.listener;

import com.aicompanion.application.service.emotion.EmotionAnalysisCacheService;
import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * 异步情绪更新事件监听器
 * <p>
 * 监听对话完成事件，异步使用HybridEmotionAnalyzer分析用户情绪，
 * 并将结果缓存到conversation表，供下次聊天直接读取。
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class EmotionUpdateEventListener {

    private final EmotionAnalyzer hybridEmotionAnalyzer;
    private final EmotionAnalysisCacheService emotionCacheService;
    private final Executor messageTaskExecutor;

    public EmotionUpdateEventListener(
            @Qualifier("hybridEmotionAnalyzer") EmotionAnalyzer hybridEmotionAnalyzer,
            EmotionAnalysisCacheService emotionCacheService,
            @Qualifier("messageTaskExecutor") Executor messageTaskExecutor) {
        this.hybridEmotionAnalyzer = hybridEmotionAnalyzer;
        this.emotionCacheService = emotionCacheService;
        this.messageTaskExecutor = messageTaskExecutor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDialogueCompleted(DialogueCompletedEvent event) {
        if (event.getConversationId() == null || event.getUserMessage() == null) {
            log.debug("跳过情绪更新: conversationId或userMessage为null");
            return;
        }

        log.debug("接收到情绪更新事件: conversationId={}, userMessage={}",
                event.getConversationId(), event.getUserMessage());

        messageTaskExecutor.execute(() -> {
            try {
                List<?> recentHistory = event.getRecentHistory() != null
                        ? event.getRecentHistory()
                        : List.of();

                @SuppressWarnings("unchecked")
                var analysis = hybridEmotionAnalyzer.analyze(
                        event.getUserMessage(),
                        (List<com.aicompanion.domain.entity.Message>) recentHistory
                );

                emotionCacheService.updateCachedEmotion(event.getConversationId(), analysis);
                log.info("异步情绪更新完成: conversationId={}, emotionType={}, score={}",
                        event.getConversationId(),
                        analysis.getEmotionType(),
                        analysis.getEmotionScore());

            } catch (Exception e) {
                log.error("异步情绪更新失败: conversationId={}, error={}",
                        event.getConversationId(), e.getMessage(), e);
            }
        });
    }
}
