package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.Memory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 记忆Mapper接口
 *
 * 提供记忆数据的CRUD操作和自定义查询
 * 支持向量相似度搜索（使用pgvector的<=>操作符）
 *
 * @author AI Companion Team
 */
@Mapper
public interface MemoryMapper extends BaseMapper<Memory> {

    /**
     * 根据AI宠物ID查询所有记忆
     *
     * @param aiPetId AI宠物ID
     * @return 记忆列表
     */
    @Select("SELECT * FROM t_memory WHERE ai_pet_id = #{aiPetId} ORDER BY importance DESC, created_at DESC")
    List<Memory> selectByAiPetId(@Param("aiPetId") Long aiPetId);

    /**
     * 根据AI宠物ID分页查询记忆（按时间倒序，排除向量列）
     */
    @Select("SELECT id, ai_pet_id, memory_type, conversation_id, subject, content, " +
            "importance, mentioned_count, last_mentioned_at, created_at, updated_at " +
            "FROM t_memory WHERE ai_pet_id = #{aiPetId} " +
            "ORDER BY created_at DESC LIMIT #{size} OFFSET #{offset}")
    List<Memory> selectByAiPetIdPaged(@Param("aiPetId") Long aiPetId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    /**
     * 根据AI宠物ID和记忆类型分页查询记忆（按时间倒序，排除向量列）
     */
    @Select("SELECT id, ai_pet_id, memory_type, conversation_id, subject, content, " +
            "importance, mentioned_count, last_mentioned_at, created_at, updated_at " +
            "FROM t_memory WHERE ai_pet_id = #{aiPetId} AND memory_type = #{memoryType} " +
            "ORDER BY created_at DESC LIMIT #{size} OFFSET #{offset}")
    List<Memory> selectByAiPetIdAndTypePaged(@Param("aiPetId") Long aiPetId,
                                              @Param("memoryType") String memoryType,
                                              @Param("offset") int offset,
                                              @Param("size") int size);

    /**
     * 根据AI宠物ID和记忆类型查询记忆
     *
     * @param aiPetId AI宠物ID
     * @param memoryType 记忆类型
     * @return 记忆列表
     */
    @Select("SELECT * FROM t_memory WHERE ai_pet_id = #{aiPetId} AND memory_type = #{memoryType} " +
            "ORDER BY importance DESC, created_at DESC")
    List<Memory> selectByAiPetIdAndType(@Param("aiPetId") Long aiPetId,
                                          @Param("memoryType") String memoryType);

    /**
     * 根据重要性查询Top-N记忆
     *
     * @param aiPetId AI宠物ID
     * @param limit 返回数量限制
     * @return Top-N重要记忆列表
     */
    @Select("SELECT * FROM t_memory WHERE ai_pet_id = #{aiPetId} " +
            "ORDER BY importance DESC, mentioned_count DESC " +
            "LIMIT #{limit}")
    List<Memory> selectTopNByImportance(@Param("aiPetId") Long aiPetId,
                                         @Param("limit") int limit);

    /**
     * 向量相似度搜索（使用pgvector的余弦距离）
     *
     * 注意：此查询需要向量嵌入作为输入，返回按相似度排序的结果
     * 相似度计算公式：1 - (vector1 <=> vector2)
     *
     * @param aiPetId AI宠物ID
     * @param vectorEmbedding 向量嵌入（数组格式，例如：'{0.1,0.2,0.3,...}'）
     * @param limit 返回数量限制
     * @return 按相似度降序排列的记忆列表
     */
    @Select("WITH query_vector AS (SELECT CAST(#{vectorEmbedding} AS vector(1024)) AS vec) " +
            "SELECT m.*, " +
            "1 - (m.vector_embedding <=> qv.vec) AS similarity " +
            "FROM t_memory m, query_vector qv " +
            "WHERE m.ai_pet_id = #{aiPetId} " +
            "  AND m.vector_embedding IS NOT NULL " +
            "ORDER BY m.vector_embedding <=> qv.vec ASC " +
            "LIMIT #{limit}")
    List<Memory> vectorSearch(@Param("aiPetId") Long aiPetId,
                              @Param("vectorEmbedding") String vectorEmbedding,
                              @Param("limit") int limit);

    /**
     * 向量相似度搜索（带相似度阈值过滤）
     * 只返回相似度大于等于阈值的记忆
     *
     * @param aiPetId AI宠物ID
     * @param vectorEmbedding 向量嵌入
     * @param limit 返回数量限制
     * @param minSimilarity 最小相似度阈值（0-1）
     * @return 按相似度降序排列的记忆列表
     */
    @Select("WITH query_vector AS (SELECT CAST(#{vectorEmbedding} AS vector(1024)) AS vec) " +
            "SELECT m.*, " +
            "1 - (m.vector_embedding <=> qv.vec) AS similarity " +
            "FROM t_memory m, query_vector qv " +
            "WHERE m.ai_pet_id = #{aiPetId} " +
            "  AND m.vector_embedding IS NOT NULL " +
            "  AND (1 - (m.vector_embedding <=> qv.vec)) >= #{minSimilarity} " +
            "ORDER BY m.vector_embedding <=> qv.vec ASC " +
            "LIMIT #{limit}")
    List<Memory> vectorSearchWithThreshold(@Param("aiPetId") Long aiPetId,
                                            @Param("vectorEmbedding") String vectorEmbedding,
                                            @Param("limit") int limit,
                                            @Param("minSimilarity") double minSimilarity);

    /**
     * 关键词模糊搜索（匹配content和subject字段）
     */
    @Select("SELECT id, ai_pet_id, memory_type, conversation_id, subject, content, " +
            "importance, mentioned_count, last_mentioned_at, created_at, updated_at " +
            "FROM t_memory WHERE ai_pet_id = #{aiPetId} " +
            "  AND (content ILIKE '%' || #{keyword} || '%' OR subject ILIKE '%' || #{keyword} || '%') " +
            "ORDER BY importance DESC, created_at DESC " +
            "LIMIT #{limit}")
    List<Memory> searchByKeyword(@Param("aiPetId") Long aiPetId,
                                 @Param("keyword") String keyword,
                                 @Param("limit") int limit);

    /**
     * 增加提及次数
     *
     * @param memoryId 记忆ID
     * @return 更新行数
     */
    @Update("UPDATE t_memory SET " +
            "mentioned_count = mentioned_count + 1, " +
            "last_mentioned_at = CURRENT_TIMESTAMP, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{memoryId}")
    int incrementMentionCount(@Param("memoryId") Long memoryId);

    /**
     * 更新重要性分数
     *
     * @param memoryId 记忆ID
     * @param importance 新的重要性分数（0-1）
     * @return 更新行数
     */
    @Update("UPDATE t_memory SET " +
            "importance = #{importance}, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{memoryId}")
    int updateImportance(@Param("memoryId") Long memoryId,
                        @Param("importance") double importance);

    /**
     * 查询指定日期之后的记忆
     *
     * @param aiPetId AI宠物ID
     * @param cutoffDate 截止日期
     * @return 记忆列表
     */
    @Select("SELECT * FROM t_memory " +
            "WHERE ai_pet_id = #{aiPetId} " +
            "  AND created_at >= #{cutoffDate} " +
            "ORDER BY created_at DESC")
    List<Memory> selectRecentMemories(@Param("aiPetId") Long aiPetId,
                                      @Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * 统计AI宠物的记忆总数
     *
     * @param aiPetId AI宠物ID
     * @return 记忆总数
     */
    @Select("SELECT COUNT(*) FROM t_memory WHERE ai_pet_id = #{aiPetId}")
    int countByAiPetId(@Param("aiPetId") Long aiPetId);

    /**
     * 统计AI宠物的记忆总数（按类型）
     *
     * @param aiPetId AI宠物ID
     * @param memoryType 记忆类型
     * @return 记忆总数
     */
    @Select("SELECT COUNT(*) FROM t_memory WHERE ai_pet_id = #{aiPetId} AND memory_type = #{memoryType}")
    int countByAiPetIdAndType(@Param("aiPetId") Long aiPetId,
                              @Param("memoryType") String memoryType);

    /**
     * 根据对话ID查询记忆（用于信息追踪）
     *
     * @param conversationId 对话ID
     * @return 记忆列表
     */
    @Select("SELECT * FROM t_memory WHERE conversation_id = #{conversationId} " +
            "ORDER BY importance DESC, created_at DESC")
    List<Memory> selectByConversationId(@Param("conversationId") Long conversationId);

    /**
     * 查询从未被提及过的记忆
     * 用于清理或重要性调整
     *
     * @param aiPetId AI宠物ID
     * @param daysCreated 创建天数前的记忆
     * @return 未被提及的记忆列表
     */
    @Select("SELECT * FROM t_memory " +
            "WHERE ai_pet_id = #{aiPetId} " +
            "  AND mentioned_count = 0 " +
            "  AND created_at <= CURRENT_DATE - INTERVAL '#{daysCreated} days' " +
            "ORDER BY created_at ASC")
    List<Memory> selectNeverMentioned(@Param("aiPetId") Long aiPetId,
                                     @Param("daysCreated") int daysCreated);

    /**
     * 批量更新记忆重要性
     * 用于定期衰减或批量调整
     *
     * @param aiPetId AI宠物ID
     * @param decayFactor 衰减因子（0-1，例如0.9表示衰减10%）
     * @param daysBefore 只更新N天前的记忆
     * @return 更新行数
     */
    @Update("UPDATE t_memory SET " +
            "importance = LEAST(1.0, importance * #{decayFactor}), " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE ai_pet_id = #{aiPetId} " +
            "  AND created_at <= CURRENT_DATE - INTERVAL '#{daysBefore} days' " +
            "  AND importance > 0.1") // 保留重要性较高的记忆
    int batchDecayImportance(@Param("aiPetId") Long aiPetId,
                             @Param("decayFactor") double decayFactor,
                             @Param("daysBefore") int daysBefore);
}
