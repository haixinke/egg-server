package com.aicompanion.application.service;

import com.aicompanion.domain.dto.request.CreateAiPetRequest;
import com.aicompanion.domain.dto.request.UpdateAiPetRequest;
import com.aicompanion.domain.dto.response.AiPetInfoResponse;
import com.aicompanion.domain.entity.AiPet;

import java.util.List;

/**
 * AI宠物服务接口
 *
 * @author AI Companion Team
 */
public interface AiPetService {

    /**
     * 创建AI宠物
     *
     * @param userId 用户ID
     * @param request 创建请求
     * @return AI宠物信息响应
     */
    AiPetInfoResponse createAiPet(Long userId, CreateAiPetRequest request);

    /**
     * 根据用户ID查询AI宠物列表
     *
     * @param userId 用户ID
     * @return AI宠物列表
     */
    List<AiPet> getAiPetsByUserId(Long userId);

    /**
     * 查询用户的活跃AI宠物
     *
     * @param userId 用户ID
     * @return 活跃AI宠物，不存在则返回null
     */
    AiPet getActiveAiPet(Long userId);

    /**
     * 根据AI宠物ID查询
     *
     * @param aiPetId AI宠物ID
     * @return AI宠物实体
     */
    AiPet getAiPetById(Long aiPetId);

    /**
     * 更新AI宠物性格参数（带乐观锁）
     *
     * @param aiPetId AI宠物ID
     * @param rationalityDelta 理性值变化量
     * @param empathyDelta 共情值变化量
     * @param humorDelta 幽默值变化量
     * @return 是否更新成功
     */
    boolean updatePersonality(Long aiPetId, double rationalityDelta, double empathyDelta, double humorDelta);

    /**
     * 增加AI宠物经验值（带乐观锁）
     *
     * @param aiPetId AI宠物ID
     * @param experience 经验值
     * @return 是否增加成功
     */
    boolean addExperience(Long aiPetId, int experience);

    /**
     * 检查AI宠物是否属于指定用户
     *
     * @param aiPetId AI宠物ID
     * @param userId 用户ID
     * @return true-属于，false-不属于
     */
    boolean isAiPetOwnedByUser(Long aiPetId, Long userId);

    /**
     * 将AI宠物实体转换为响应DTO
     *
     * @param aiPet AI宠物实体
     * @return AI宠物信息响应
     */
    AiPetInfoResponse convertToResponse(AiPet aiPet);

    /**
     * 更新AI宠物信息
     *
     * @param userId 用户ID
     * @param aiPetId AI宠物ID
     * @param request 更新请求
     * @return 更新后的AI宠物信息
     */
    AiPetInfoResponse updateAiPet(Long userId, Long aiPetId, UpdateAiPetRequest request);
}
