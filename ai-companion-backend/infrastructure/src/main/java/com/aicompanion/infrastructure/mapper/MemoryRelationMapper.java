package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.MemoryRelation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 记忆关联Mapper接口
 *
 * 提供记忆关联的CRUD操作和自定义查询
 * 支持构建记忆图谱的节点和边查询
 *
 * @author AI Companion Team
 */
@Mapper
public interface MemoryRelationMapper extends BaseMapper<MemoryRelation> {

    /**
     * 根据源记忆ID查询所有关联
     * 查询：source_memory_id → target_memory_id
     *
     * @param sourceMemoryId 源记忆ID
     * @return 关联列表
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id = #{sourceMemoryId} " +
            "ORDER BY created_at DESC")
    List<MemoryRelation> selectBySourceId(@Param("sourceMemoryId") Long sourceMemoryId);

    /**
     * 根据目标记忆ID查询所有关联
     * 查询：source_memory_id → target_memory_id
     *
     * @param targetMemoryId 目标记忆ID
     * @return 关联列表
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE target_memory_id = #{targetMemoryId} " +
            "ORDER BY created_at DESC")
    List<MemoryRelation> selectByTargetId(@Param("targetMemoryId") Long targetMemoryId);

    /**
     * 根据源记忆ID和关系类型查询关联
     *
     * @param sourceMemoryId 源记忆ID
     * @param relationType 关系类型
     * @return 关联列表
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id = #{sourceMemoryId} " +
            "  AND relation_type = #{relationType} " +
            "ORDER BY created_at DESC")
    List<MemoryRelation> selectBySourceIdAndType(@Param("sourceMemoryId") Long sourceMemoryId,
                                                  @Param("relationType") String relationType);

    /**
     * 查询记忆的所有关联（作为源或目标）
     * 返回与指定记忆相关的所有关联
     *
     * @param memoryId 记忆ID
     * @return 关联列表
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id = #{memoryId} " +
            "   OR target_memory_id = #{memoryId} " +
            "ORDER BY created_at DESC")
    List<MemoryRelation> selectRelatedRelations(@Param("memoryId") Long memoryId);

    /**
     * 查询两个记忆之间的关联
     *
     * @param sourceMemoryId 源记忆ID
     * @param targetMemoryId 目标记忆ID
     * @return 关联，如果不存在返回null
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id = #{sourceMemoryId} " +
            "  AND target_memory_id = #{targetMemoryId} " +
            "LIMIT 1")
    MemoryRelation selectRelation(@Param("sourceMemoryId") Long sourceMemoryId,
                                  @Param("targetMemoryId") Long targetMemoryId);

    /**
     * 查询两个记忆之间的关联（指定关系类型）
     *
     * @param sourceMemoryId 源记忆ID
     * @param targetMemoryId 目标记忆ID
     * @param relationType 关系类型
     * @return 关联，如果不存在返回null
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id = #{sourceMemoryId} " +
            "  AND target_memory_id = #{targetMemoryId} " +
            "  AND relation_type = #{relationType} " +
            "LIMIT 1")
    MemoryRelation selectRelationWithType(@Param("sourceMemoryId") Long sourceMemoryId,
                                          @Param("targetMemoryId") Long targetMemoryId,
                                          @Param("relationType") String relationType);

    /**
     * 统计记忆的出度（作为源记忆的关联数）
     *
     * @param sourceMemoryId 源记忆ID
     * @return 出度数量
     */
    @Select("SELECT COUNT(*) FROM t_memory_relation WHERE source_memory_id = #{sourceMemoryId}")
    int countOutDegree(@Param("sourceMemoryId") Long sourceMemoryId);

    /**
     * 统计记忆的入度（作为目标记忆的关联数）
     *
     * @param targetMemoryId 目标记忆ID
     * @return 入度数量
     */
    @Select("SELECT COUNT(*) FROM t_memory_relation WHERE target_memory_id = #{targetMemoryId}")
    int countInDegree(@Param("targetMemoryId") Long targetMemoryId);

    /**
     * 删除记忆的所有关联
     * 用于删除记忆时清理关联数据
     *
     * @param memoryId 记忆ID
     * @return 删除行数
     */
    @Delete("DELETE FROM t_memory_relation " +
            "WHERE source_memory_id = #{memoryId} " +
            "   OR target_memory_id = #{memoryId}")
    int deleteByMemoryId(@Param("memoryId") Long memoryId);

    /**
     * 查询AI宠物的所有记忆关联
     * 通过JOIN查询获取记忆ID，然后返回关联
     *
     * @param aiPetId AI宠物ID
     * @return 关联列表
     */
    @Select("SELECT mr.* FROM t_memory_relation mr " +
            "INNER JOIN t_memory m1 ON mr.source_memory_id = m1.id " +
            "INNER JOIN t_memory m2 ON mr.target_memory_id = m2.id " +
            "WHERE m1.ai_pet_id = #{aiPetId} AND m2.ai_pet_id = #{aiPetId} " +
            "ORDER BY mr.created_at DESC")
    List<MemoryRelation> selectByAiPetId(@Param("aiPetId") Long aiPetId);

    /**
     * 查询记忆的邻居节点（BFS深度1）
     * 返回直接相关的记忆ID列表
     *
     * @param memoryId 记忆ID
     * @return 相关记忆ID列表（去重）
     */
    @Select("(SELECT target_memory_id AS related_memory_id FROM t_memory_relation WHERE source_memory_id = #{memoryId}) " +
            "UNION " +
            "(SELECT source_memory_id AS related_memory_id FROM t_memory_relation WHERE target_memory_id = #{memoryId})")
    List<Long> selectNeighborMemoryIds(@Param("memoryId") Long memoryId);

    /**
     * 批量查询多个记忆的1-hop邻居记忆ID
     * 用于检索时的关联扩展
     *
     * @param memoryIds 记忆ID列表
     * @param limit 返回数量限制
     * @return 去重后的邻居记忆ID列表
     */
    @Select("<script>" +
            "SELECT DISTINCT neighbor_id FROM (" +
            "  SELECT target_memory_id AS neighbor_id FROM t_memory_relation " +
            "  WHERE source_memory_id IN " +
            "  <foreach collection='memoryIds' item='id' open='(' separator=',' close=')'>" +
            "    #{id}" +
            "  </foreach>" +
            "  UNION " +
            "  SELECT source_memory_id AS neighbor_id FROM t_memory_relation " +
            "  WHERE target_memory_id IN " +
            "  <foreach collection='memoryIds' item='id' open='(' separator=',' close=')'>" +
            "    #{id}" +
            "  </foreach>" +
            ") neighbors " +
            "LIMIT #{limit}" +
            "</script>")
    List<Long> selectNeighborMemoryIdsBatch(@Param("memoryIds") List<Long> memoryIds, @Param("limit") int limit);

    /**
     * 批量查询记忆之间的关联
     * 用于构建局部记忆图谱
     *
     * @param memoryIds 记忆ID列表
     * @return 关联列表
     */
    @Select("<script>" +
            "SELECT * FROM t_memory_relation " +
            "WHERE source_memory_id IN " +
            "<foreach collection='memoryIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "ORDER BY created_at DESC" +
            "</script>")
    List<MemoryRelation> selectByMemoryIds(@Param("memoryIds") List<Long> memoryIds);

    /**
     * 统计AI宠物的记忆关联总数
     *
     * @param aiPetId AI宠物ID
     * @return 关联总数
     */
    @Select("SELECT COUNT(*) FROM t_memory_relation mr " +
            "INNER JOIN t_memory m ON mr.source_memory_id = m.id " +
            "WHERE m.ai_pet_id = #{aiPetId}")
    int countByAiPetId(@Param("aiPetId") Long aiPetId);

    /**
     * 查询指定关系类型的所有关联
     *
     * @param relationType 关系类型
     * @return 关联列表
     */
    @Select("SELECT * FROM t_memory_relation " +
            "WHERE relation_type = #{relationType} " +
            "ORDER BY created_at DESC " +
            "LIMIT 1000")
    List<MemoryRelation> selectByRelationType(@Param("relationType") String relationType);
}
