package com.aicompanion.infrastructure.repository.mapper;

import com.aicompanion.domain.entity.AiPet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * AI宠物Mapper接口
 *
 * @author AI Companion Team
 */
@Mapper
public interface AiPetMapper extends com.baomidou.mybatisplus.core.mapper.BaseMapper<AiPet> {

    /**
     * 根据用户ID查询AI宠物列表
     *
     * @param userId 用户ID
     * @return AI宠物列表
     */
    @Select("SELECT * FROM t_ai_pet WHERE user_id = #{userId} AND status = 1 ORDER BY created_at DESC")
    List<AiPet> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID查询活跃的AI宠物（最多一个）
     *
     * @param userId 用户ID
     * @return AI宠物实体
     */
    @Select("SELECT * FROM t_ai_pet WHERE user_id = #{userId} AND status = 1 ORDER BY created_at DESC LIMIT 1")
    AiPet selectActiveByUserId(@Param("userId") Long userId);

    /**
     * 更新AI成长经验值和等级（乐观锁）
     * <p>
     * 原子性更新经验值和等级，每100经验值升1级
     * </p>
     *
     * @param aiPetId AI宠物ID
     * @param experienceExp 经验值增量
     * @param version 版本号
     * @return 更新行数
     */
    @Update("UPDATE t_ai_pet SET " +
            "experience = experience + #{experienceExp}, " +
            "level = GREATEST(1, (experience + #{experienceExp}) / 100 + 1), " +
            "version = version + 1, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{aiPetId} AND version = #{version}")
    int incrementExperienceWithVersion(@Param("aiPetId") Long aiPetId,
                                       @Param("experienceExp") Integer experienceExp,
                                       @Param("version") Integer version);

    /**
     * 更新AI性格参数（乐观锁 + CLAMP约束）
     * <p>
     * 使用 GREATEST(0.0, LEAST(1.0, ...)) 确保性格参数始终在 [0, 1] 范围内
     * </p>
     *
     * @param aiPetId AI宠物ID
     * @param rationalityExp 理性值增量
     * @param empathyExp 共情值增量
     * @param humorExp 幽默值增量
     * @param version 版本号
     * @return 更新行数
     */
    @Update("UPDATE t_ai_pet SET " +
            "rationality = GREATEST(0.0, LEAST(1.0, COALESCE(rationality, 0.5) + #{rationalityExp})), " +
            "empathy = GREATEST(0.0, LEAST(1.0, COALESCE(empathy, 0.5) + #{empathyExp})), " +
            "humor = GREATEST(0.0, LEAST(1.0, COALESCE(humor, 0.5) + #{humorExp})), " +
            "version = version + 1, " +
            "updated_at = CURRENT_TIMESTAMP " +
            "WHERE id = #{aiPetId} AND version = #{version}")
    int updatePersonalityWithVersion(@Param("aiPetId") Long aiPetId,
                                     @Param("rationalityExp") Double rationalityExp,
                                     @Param("empathyExp") Double empathyExp,
                                     @Param("humorExp") Double humorExp,
                                     @Param("version") Integer version);

    /**
     * 查询用户的AI宠物数量
     *
     * @param userId 用户ID
     * @return AI宠物数量
     */
    @Select("SELECT COUNT(*) FROM t_ai_pet WHERE user_id = #{userId} AND status = 1")
    int countByUserId(@Param("userId") Long userId);
}
