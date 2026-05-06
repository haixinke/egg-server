package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;

import java.util.List;

/**
 * 记忆提取服务接口
 *
 * 负责从对话中提取结构化记忆和记忆关联
 *
 * @author AI Companion Team
 */
public interface MemoryExtractor {

    /**
     * 从对话中提取记忆
     *
     * @param aiPetId AI宠物ID
     * @param userMessage 用户消息
     * @param aiResponse AI回复
     * @return 提取的记忆列表
     * @throws MemoryExtractionException 提取失败时抛出
     */
    List<Memory> extractMemories(Long aiPetId, String userMessage, String aiResponse) throws MemoryExtractionException;

    /**
     * 从对话中提取记忆关联
     *
     * @param memories 新提取的记忆列表
     * @param existingMemories 已存在的记忆列表（用于建立关联）
     * @return 提取的记忆关联列表
     * @throws MemoryExtractionException 提取失败时抛出
     */
    List<MemoryRelation> extractRelations(List<Memory> memories, List<Memory> existingMemories) throws MemoryExtractionException;

    /**
     * 检查提取器是否可用
     *
     * @return true如果提取器可用，false如果不可用
     */
    boolean isAvailable();
}
