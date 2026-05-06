package com.aicompanion.application.service;

import com.aicompanion.domain.dto.request.CreateConversationRequest;
import com.aicompanion.domain.dto.response.ConversationDetailResponse;
import com.aicompanion.domain.dto.response.ConversationResponse;

import java.util.List;

/**
 * 对话服务接口
 *
 * @author AI Companion Team
 */
public interface ConversationService {

    /**
     * 创建新对话
     *
     * @param userId 用户ID
     * @param request 创建请求
     * @return 对话响应
     */
    ConversationResponse createConversation(Long userId, CreateConversationRequest request);

    /**
     * 获取对话列表（分页）
     *
     * @param userId  用户ID
     * @param pageNum 页码（从1开始）
     * @param pageSize 页大小
     * @return 对话列表
     */
    List<ConversationResponse> getConversationList(Long userId, int pageNum, int pageSize);

    /**
     * 获取对话详情
     *
     * @param conversationId 对话ID
     * @return 对话详情
     */
    ConversationDetailResponse getConversationDetail(Long conversationId);

    /**
     * 更新对话标题
     *
     * @param conversationId 对话ID
     * @param title 新标题
     */
    void updateConversationTitle(Long conversationId, String title);

    /**
     * 删除对话
     *
     * @param conversationId 对话ID
     */
    void deleteConversation(Long conversationId);

    /**
     * 增加消息计数（内部方法）
     *
     * @param conversationId 对话ID
     */
    void incrementMessageCount(Long conversationId);
}
