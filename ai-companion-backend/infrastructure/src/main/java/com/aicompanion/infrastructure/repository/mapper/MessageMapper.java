package com.aicompanion.infrastructure.repository.mapper;

import com.aicompanion.domain.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息Mapper接口
 *
 * 注意：t_message是分区表，查询时最好包含created_at分区键
 *
 * @author AI Companion Team
 */
@Mapper
public interface MessageMapper extends com.baomidou.mybatisplus.core.mapper.BaseMapper<Message> {

    /**
     * 根据对话ID查询消息历史（按时间倒序，限制数量）
     *
     * @param conversationId 对话ID
     * @param limit          限制数量
     * @return 消息列表
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}")
    List<Message> selectByConversationIdLimit(@Param("conversationId") Long conversationId,
                                              @Param("limit") int limit);

    /**
     * 根据对话ID查询消息历史（按时间倒序，分页）
     *
     * @param conversationId 对话ID
     * @param offset         偏移量
     * @param limit          限制数量
     * @return 消息列表
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit} OFFSET #{offset}")
    List<Message> selectByConversationIdWithPaging(@Param("conversationId") Long conversationId,
                                                   @Param("offset") long offset,
                                                   @Param("limit") int limit);

    /**
     * 根据对话ID和时间范围查询消息（用于分页加载）
     *
     * @param conversationId 对话ID
     * @param before         查询此时间之前的消息
     * @param limit          限制数量
     * @return 消息列表
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "AND created_at < #{before} " +
            "ORDER BY created_at DESC " +
            "LIMIT #{limit}")
    List<Message> selectByConversationIdBeforeTime(@Param("conversationId") Long conversationId,
                                                  @Param("before") LocalDateTime before,
                                                  @Param("limit") int limit);

    /**
     * 根据对话ID和时间范围查询消息（用于加载最新消息）
     *
     * @param conversationId 对话ID
     * @param after          查询此时间之后的消息
     * @param limit          限制数量
     * @return 消息列表
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "AND created_at > #{after} " +
            "ORDER BY created_at ASC " +
            "LIMIT #{limit}")
    List<Message> selectByConversationIdAfterTime(@Param("conversationId") Long conversationId,
                                                 @Param("after") LocalDateTime after,
                                                 @Param("limit") int limit);

    /**
     * 根据messageId查询消息（幂等性检查）
     *
     * @param messageId 客户端生成的消息ID
     * @return 消息实体
     */
    @Select("SELECT * FROM t_message WHERE message_id = #{messageId} LIMIT 1")
    Message selectByMessageId(@Param("messageId") String messageId);

    /**
     * 统计对话的消息数量
     *
     * @param conversationId 对话ID
     * @return 消息数量
     */
    @Select("SELECT COUNT(*) FROM t_message WHERE conversation_id = #{conversationId}")
    int countByConversationId(@Param("conversationId") Long conversationId);

    /**
     * 查询对话的最新一条消息
     *
     * @param conversationId 对话ID
     * @return 消息实体
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "ORDER BY created_at DESC " +
            "LIMIT 1")
    Message selectLatestByConversationId(@Param("conversationId") Long conversationId);

    /**
     * 查询对话的第一条消息
     *
     * @param conversationId 对话ID
     * @return 消息实体
     */
    @Select("SELECT * FROM t_message " +
            "WHERE conversation_id = #{conversationId} " +
            "ORDER BY created_at ASC " +
            "LIMIT 1")
    Message selectFirstByConversationId(@Param("conversationId") Long conversationId);
}
