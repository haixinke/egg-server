package com.aicompanion.infrastructure.repository.mapper;

import com.aicompanion.domain.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

/**
 * 对话会话Mapper接口
 *
 * @author AI Companion Team
 */
@Mapper
public interface ConversationMapper extends com.baomidou.mybatisplus.core.mapper.BaseMapper<Conversation> {

    /**
     * 根据用户ID查询对话列表（分页）
     *
     * @param userId 用户ID
     * @param offset 偏移量
     * @param limit 限制数量
     * @return 对话列表
     */
    @Select("SELECT * FROM t_conversation " +
            "WHERE user_id = #{userId} " +
            "ORDER BY last_message_at DESC NULLS LAST, created_at DESC " +
            "LIMIT #{limit} OFFSET #{offset}")
    List<Conversation> selectByUserIdWithPaging(@Param("userId") Long userId,
                                                @Param("offset") Long offset,
                                                @Param("limit") Long limit);

    /**
     * 根据用户ID查询对话列表（按最后消息时间倒序）
     *
     * @param userId 用户ID
     * @return 对话列表
     */
    @Select("SELECT * FROM t_conversation " +
            "WHERE user_id = #{userId} " +
            "ORDER BY last_message_at DESC NULLS LAST, created_at DESC")
    List<Conversation> selectByUserIdOrderByLastMessage(@Param("userId") Long userId);

    /**
     * 根据用户ID和AI宠物ID查询对话列表
     *
     * @param userId  用户ID
     * @param aiPetId AI宠物ID
     * @return 对话列表
     */
    @Select("SELECT * FROM t_conversation " +
            "WHERE user_id = #{userId} AND ai_pet_id = #{aiPetId} " +
            "ORDER BY last_message_at DESC NULLS LAST, created_at DESC")
    List<Conversation> selectByUserIdAndAiPetId(@Param("userId") Long userId,
                                               @Param("aiPetId") Long aiPetId);

    /**
     * 更新对话的最后消息时间和消息计数
     *
     * @param conversationId 对话ID
     * @return 更新行数
     */
    @Update("UPDATE t_conversation SET " +
            "message_count = message_count + 1, " +
            "last_message_at = CURRENT_TIMESTAMP, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{conversationId}")
    int incrementMessageCount(@Param("conversationId") Long conversationId);

    /**
     * 统计用户的对话数量
     *
     * @param userId 用户ID
     * @return 对话数量
     */
    @Select("SELECT COUNT(*) FROM t_conversation WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    /**
     * 查询用户最近的一条对话
     *
     * @param userId 用户ID
     * @return 对话实体
     */
    @Select("SELECT * FROM t_conversation " +
            "WHERE user_id = #{userId} " +
            "ORDER BY last_message_at DESC NULLS LAST, created_at DESC " +
            "LIMIT 1")
    Conversation selectLatestByUserId(@Param("userId") Long userId);

    /**
     * 更新对话的最新情绪缓存
     *
     * @param conversationId    对话ID
     * @param emotionType       情绪类型
     * @param emotionScore      情绪分数
     * @param emotionReason     情绪分析原因
     * @param emotionConfidence 情绪分析置信度
     * @return 更新行数
     */
    @Update("UPDATE t_conversation SET " +
            "latest_emotion_type = #{emotionType}, " +
            "latest_emotion_score = #{emotionScore}, " +
            "latest_emotion_reason = #{emotionReason}, " +
            "latest_emotion_confidence = #{emotionConfidence}, " +
            "latest_emotion_updated_at = CURRENT_TIMESTAMP, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{conversationId}")
    int updateLatestEmotion(@Param("conversationId") Long conversationId,
                            @Param("emotionType") String emotionType,
                            @Param("emotionScore") BigDecimal emotionScore,
                            @Param("emotionReason") String emotionReason,
                            @Param("emotionConfidence") BigDecimal emotionConfidence);
}
