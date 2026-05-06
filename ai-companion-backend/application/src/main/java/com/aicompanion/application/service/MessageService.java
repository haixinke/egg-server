package com.aicompanion.application.service;

import com.aicompanion.domain.dto.request.SendMessageRequest;
import com.aicompanion.domain.dto.response.ChatPromptResponse;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.dto.response.MessageResponse;
import com.aicompanion.domain.dto.response.SendMessageResponse;

import java.util.List;

/**
 * 消息服务接口
 *
 * @author AI Companion Team
 */
public interface MessageService {

    /**
     * 发送消息并获取AI回复
     *
     * @param userId 用户ID
     * @param request 发送消息请求
     * @return AI回复响应
     */
    SendMessageResponse sendMessage(Long userId, SendMessageRequest request);

    /**
     * 获取对话的消息历史
     *
     * @param conversationId 对话ID
     * @param limit 限制数量（默认50，最多100）
     * @return 消息历史列表
     */
    List<MessageResponse> getMessageHistory(Long conversationId, Integer limit);

    /**
     * 获取对话的消息历史（使用默认limit）
     *
     * @param conversationId 对话ID
     * @return 消息历史列表
     */
    List<MessageResponse> getMessageHistory(Long conversationId);

    /**
     * 分析用户消息的情绪
     *
     * @param content 消息内容
     * @return 情绪分析结果
     */
    EmotionAnalysis analyzeEmotion(String content);

    /**
     * 检查消息幂等性
     *
     * @param conversationId 对话ID
     * @param messageId 客户端生成的消息ID
     * @return true-消息已存在，false-消息不存在
     */
    boolean checkMessageIdempotence(Long conversationId, String messageId);

    /**
     * 获取AI消息的LLM提示词
     *
     * @param userId 用户ID（用于权限校验）
     * @param conversationId 对话ID
     * @param messageId 消息ID
     * @return 包含提示词的响应
     */
    ChatPromptResponse getChatPrompt(Long userId, Long conversationId, Long messageId);
}
