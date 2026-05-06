package com.aicompanion.application.service.emotion;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Conversation;
import com.aicompanion.infrastructure.repository.mapper.ConversationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 情绪分析缓存服务
 *
 * 将异步LLM情绪分析结果缓存到conversation表，
 * 下次消息直接读取缓存，避免同步阻塞。
 *
 * @author AI Companion Team
 */
@Service
public class EmotionAnalysisCacheService {

    private final ConversationMapper conversationMapper;

    public EmotionAnalysisCacheService(ConversationMapper conversationMapper) {
        this.conversationMapper = conversationMapper;
    }

    /**
     * 从conversation实体读取缓存的情绪分析结果
     *
     * @param conversation 对话实体
     * @return 缓存的EmotionAnalysis，无缓存时返回null
     */
    public EmotionAnalysis getCachedEmotion(Conversation conversation) {
        if (conversation == null || !conversation.hasStoredEmotion()) {
            return null;
        }

        // 优先使用存储的原始置信度，兼容旧数据默认0.7
        Double confidence = conversation.getLatestEmotionConfidence() != null
                ? conversation.getLatestEmotionConfidence().doubleValue()
                : 0.7;

        return EmotionAnalysis.builder()
                .emotionType(conversation.getLatestEmotionType())
                .emotionScore(conversation.getLatestEmotionScore().doubleValue())
                .confidence(confidence)
                .reason(conversation.getLatestEmotionReason())
                .analyzerType("cached")
                .build();
    }

    /**
     * 将情绪分析结果持久化到conversation表
     *
     * @param conversationId 对话ID
     * @param analysis       情绪分析结果
     */
    public void updateCachedEmotion(Long conversationId, EmotionAnalysis analysis) {
        Double confidence = analysis.getConfidence() != null ? analysis.getConfidence() : 0.7;
        conversationMapper.updateLatestEmotion(
                conversationId,
                analysis.getEmotionType(),
                BigDecimal.valueOf(analysis.getEmotionScore()),
                analysis.getReason(),
                BigDecimal.valueOf(confidence)
        );
    }
}
