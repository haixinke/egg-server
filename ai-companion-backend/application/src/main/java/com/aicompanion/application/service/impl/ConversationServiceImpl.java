package com.aicompanion.application.service.impl;

import com.aicompanion.application.service.ConversationService;
import com.aicompanion.domain.dto.request.CreateConversationRequest;
import com.aicompanion.domain.dto.response.ConversationDetailResponse;
import com.aicompanion.domain.dto.response.ConversationResponse;
import com.aicompanion.domain.entity.Conversation;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.ConversationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 对话服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;

    private static final int MAX_TITLE_LENGTH = 256;
    private static final int MAX_PAGE_SIZE = 100;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    @Transactional
    public ConversationResponse createConversation(Long userId, CreateConversationRequest request) {
        log.info("创建对话: userId={}, aiPetId={}", userId, request.getAiPetId());

        // 参数校验
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }
        if (request.getAiPetId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "AI宠物ID不能为空");
        }

        // 处理标题
        String title = request.getTitle();
        if (title == null || title.trim().isEmpty()) {
            title = generateDefaultTitle();
        } else {
            title = title.trim();
            if (title.length() > MAX_TITLE_LENGTH) {
                title = title.substring(0, MAX_TITLE_LENGTH);
            }
        }

        // 创建对话
        Conversation conversation = Conversation.builder()
                .userId(userId)
                .aiPetId(request.getAiPetId())
                .title(title)
                .messageCount(0)
                .build();

        conversationMapper.insert(conversation);
        log.info("对话创建成功: conversationId={}, userId={}, title={}",
                 conversation.getId(), userId, title);

        return convertToResponse(conversation);
    }

    @Override
    public List<ConversationResponse> getConversationList(Long userId, int pageNum, int pageSize) {
        log.info("获取对话列表: userId={}, pageNum={}, pageSize={}", userId, pageNum, pageSize);

        // 参数校验
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }
        if (pageNum < 1) {
            throw new BizException(ErrorCode.BAD_REQUEST, "页码必须大于0");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "页大小必须在1-100之间");
        }

        // 计算偏移量
        long offset = (long) (pageNum - 1) * pageSize;

        // 查询数据
        List<Conversation> conversations = conversationMapper.selectByUserIdWithPaging(
                userId, offset, (long) pageSize);

        log.info("查询到{}条对话记录", conversations.size());

        return conversations.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ConversationDetailResponse getConversationDetail(Long conversationId) {
        log.info("获取对话详情: conversationId={}", conversationId);

        // 参数校验
        if (conversationId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "对话ID不能为空");
        }

        // 查询对话
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "对话不存在");
        }

        return convertToDetailResponse(conversation);
    }

    @Override
    @Transactional
    public void updateConversationTitle(Long conversationId, String title) {
        log.info("更新对话标题: conversationId={}, title={}", conversationId, title);

        // 参数校验
        if (conversationId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "对话ID不能为空");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能为空");
        }

        // 查询对话
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "对话不存在");
        }

        // 处理标题长度
        String trimmedTitle = title.trim();
        if (trimmedTitle.length() > MAX_TITLE_LENGTH) {
            trimmedTitle = trimmedTitle.substring(0, MAX_TITLE_LENGTH);
        }

        // 更新标题
        conversation.setTitle(trimmedTitle);
        conversationMapper.updateById(conversation);

        log.info("对话标题更新成功: conversationId={}, newTitle={}", conversationId, trimmedTitle);
    }

    @Override
    @Transactional
    public void deleteConversation(Long conversationId) {
        log.info("删除对话: conversationId={}", conversationId);

        // 参数校验
        if (conversationId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "对话ID不能为空");
        }

        // 检查对话是否存在
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "对话不存在");
        }

        // 删除对话
        conversationMapper.deleteById(conversationId);
        log.info("对话删除成功: conversationId={}", conversationId);
    }

    @Override
    @Transactional
    public void incrementMessageCount(Long conversationId) {
        if (conversationId == null) {
            log.warn("对话ID为空，跳过消息计数更新");
            return;
        }

        int updated = conversationMapper.incrementMessageCount(conversationId);
        if (updated > 0) {
            log.debug("消息计数更新成功: conversationId={}", conversationId);
        } else {
            log.warn("消息计数更新失败: conversationId={}", conversationId);
        }
    }

    /**
     * 生成默认标题
     *
     * @return 默认标题
     */
    private String generateDefaultTitle() {
        String timestamp = LocalDateTime.now().format(DATE_FORMATTER);
        return "对话 " + timestamp;
    }

    /**
     * 转换为响应对象
     *
     * @param conversation 对话实体
     * @return 响应对象
     */
    private ConversationResponse convertToResponse(Conversation conversation) {
        return ConversationResponse.builder()
                .id(conversation.getId())
                .aiPetId(conversation.getAiPetId())
                .title(conversation.getTitle())
                .messageCount(conversation.getMessageCount())
                .lastMessageAt(conversation.getLastMessageAt())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .build();
    }

    /**
     * 转换为详情响应对象
     *
     * @param conversation 对话实体
     * @return 详情响应对象
     */
    private ConversationDetailResponse convertToDetailResponse(Conversation conversation) {
        return ConversationDetailResponse.builder()
                .id(conversation.getId())
                .userId(conversation.getUserId())
                .aiPetId(conversation.getAiPetId())
                .title(conversation.getTitle())
                .messageCount(conversation.getMessageCount())
                .lastMessageAt(conversation.getLastMessageAt())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .build();
    }
}
