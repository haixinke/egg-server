package com.aicompanion.application.service.memory;

import com.aicompanion.domain.dto.MemoryGraphVO;
import com.aicompanion.domain.entity.Memory;

import java.util.List;

/**
 * 记忆管理服务接口
 *
 * 记忆系统的门面服务，整合记忆提取、检索、嵌入等功能
 *
 * @author AI Companion Team
 */
public interface MemoryService {

    /**
     * 提取并保存记忆（异步）
     *
     * 从对话中提取记忆，生成向量嵌入，保存到数据库
     *
     * @param aiPetId AI宠物ID
     * @param conversationId 来源对话ID（可为null）
     * @param userMessage 用户消息
     * @param aiResponse AI回复
     */
    void extractAndSaveMemories(Long aiPetId, Long conversationId, String userMessage, String aiResponse);

    /**
     * 搜索相关记忆
     *
     * 使用混合检索（向量+关键词）搜索相关记忆
     *
     * @param aiPetId AI宠物ID
     * @param query 查询文本
     * @param topK 返回数量限制
     * @return 相关记忆列表，按相关性降序排列
     */
    List<Memory> searchRelevantMemories(Long aiPetId, String query, int topK);

    /**
     * 使用预计算的向量搜索相关记忆（跳过embedding计算）
     *
     * @param aiPetId AI宠物ID
     * @param embeddingStr pgvector格式的向量字符串
     * @param topK 返回数量限制
     * @return 相关记忆列表
     */
    List<Memory> searchRelevantMemoriesWithEmbedding(Long aiPetId, String embeddingStr, int topK);

    /**
     * 更新记忆重要性
     *
     * 根据提及次数和时间衰减重新计算重要性分数
     *
     * @param memoryId 记忆ID
     */
    void updateMemoryImportance(Long memoryId);

    /**
     * 更新提及次数
     *
     * 增加记忆的被提及次数
     *
     * @param memoryId 记忆ID
     */
    void updateMentionCount(Long memoryId);

    /**
     * 获取记忆图谱
     *
     * 返回记忆节点和边的可视化数据
     *
     * @param aiPetId AI宠物ID
     * @return 记忆图谱视图对象
     */
    MemoryGraphVO getMemoryGraph(Long aiPetId);

    /**
     * 获取AI宠物的所有记忆
     *
     * @param aiPetId AI宠物ID
     * @param memoryType 记忆类型过滤（可选，为null时返回全部）
     * @return 记忆列表，按重要性和创建时间排序
     */
    List<Memory> listMemories(Long aiPetId, String memoryType);

    /**
     * 分页获取AI宠物的记忆（按时间倒序）
     *
     * @param aiPetId AI宠物ID
     * @param memoryType 记忆类型过滤（可选）
     * @param page 页码（从1开始）
     * @param size 每页大小
     * @return 记忆列表
     */
    List<Memory> listMemoriesPaged(Long aiPetId, String memoryType, int page, int size);

    /**
     * 统计记忆总数（用于分页）
     */
    int countMemories(Long aiPetId, String memoryType);

    /**
     * 检查服务可用性
     *
     * @return true如果所有依赖服务都可用，false如果任何一个不可用
     */
    boolean isAvailable();

    /**
     * 手动添加记忆
     *
     * 创建记忆实体，生成向量嵌入，保存到数据库
     *
     * @param aiPetId AI宠物ID
     * @param memoryType 记忆类型（fact/emotion/event）
     * @param subject 记忆主体
     * @param content 记忆内容
     * @param importance 重要性分数（0-1，可为null，默认0.5）
     * @return 保存后的记忆实体
     */
    Memory addManualMemory(Long aiPetId, String memoryType, String subject, String content, Double importance);
}
