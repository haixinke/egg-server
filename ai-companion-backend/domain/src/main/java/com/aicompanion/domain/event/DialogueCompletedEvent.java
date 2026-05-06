package com.aicompanion.domain.event;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Message;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 对话完成事件
 * <p>
 * 当用户和AI完成一次对话后发布此事件，用于触发AI成长逻辑
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DialogueCompletedEvent {

    /**
     * AI宠物ID
     */
    private Long aiPetId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户消息内容
     */
    private String userMessage;

    /**
     * AI回复内容
     */
    private String aiResponse;

    /**
     * 用户情绪分析结果
     */
    private EmotionAnalysis emotionAnalysis;

    /**
     * 对话ID（可选）
     */
    private Long conversationId;

    /**
     * 最近对话历史（用于异步情绪分析的上下文，可为null）
     */
    private List<Message> recentHistory;

    /**
     * 事件发生时间
     */
    private LocalDateTime timestamp;

    /**
     * 验证事件数据的完整性
     */
    public void validate() {
        Objects.requireNonNull(aiPetId, "aiPetId cannot be null");
        Objects.requireNonNull(userId, "userId cannot be null");
        Objects.requireNonNull(userMessage, "userMessage cannot be null");
        Objects.requireNonNull(aiResponse, "aiResponse cannot be null");
        Objects.requireNonNull(emotionAnalysis, "emotionAnalysis cannot be null");

        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }

        log.debug("DialogueCompletedEvent validated: aiPetId={}, userId={}, emotionType={}",
                aiPetId, userId, emotionAnalysis.getEmotionType());
    }

    /**
     * 判断对话是否为深度对话（消息长度超过阈值）
     */
    public boolean isDeepConversation() {
        return userMessage != null && userMessage.length() > 100;
    }

    /**
     * 判断用户情绪是否为负面
     * <p>
     * 覆盖悲伤系（sad, lonely, anxious）和生气
     * </p>
     */
    public boolean isNegativeEmotion() {
        if (emotionAnalysis == null || emotionAnalysis.getEmotionType() == null) {
            return false;
        }
        String emotionType = emotionAnalysis.getEmotionType().toLowerCase();
        return "sad".equals(emotionType) || "angry".equals(emotionType)
                || "anxious".equals(emotionType) || "lonely".equals(emotionType);
    }

    /**
     * 判断用户情绪是否为正面
     * <p>
     * 覆盖开心系（happy, excited, grateful）
     * </p>
     */
    public boolean isPositiveEmotion() {
        if (emotionAnalysis == null || emotionAnalysis.getEmotionType() == null) {
            return false;
        }
        String emotionType = emotionAnalysis.getEmotionType().toLowerCase();
        return "happy".equals(emotionType) || "excited".equals(emotionType)
                || "grateful".equals(emotionType);
    }

    /**
     * 获取对话总长度（用户消息 + AI回复）
     */
    public int getTotalLength() {
        int userLen = userMessage != null ? userMessage.length() : 0;
        int aiLen = aiResponse != null ? aiResponse.length() : 0;
        return userLen + aiLen;
    }
}
