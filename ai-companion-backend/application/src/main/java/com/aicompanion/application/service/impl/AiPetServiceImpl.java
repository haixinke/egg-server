package com.aicompanion.application.service.impl;

import com.aicompanion.application.service.AiPetService;
import com.aicompanion.application.service.domain.EightCharCalculator;
import com.aicompanion.application.service.domain.EightCharCalculator.EightCharResult;
import com.aicompanion.application.service.domain.PersonalityInitService;
import com.aicompanion.domain.dto.request.CreateAiPetRequest;
import com.aicompanion.domain.dto.request.UpdateAiPetRequest;
import com.aicompanion.domain.dto.response.AiPetInfoResponse;
import com.aicompanion.domain.dto.response.AiPetInfoResponse.Personality;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.enums.ZodiacSign;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * AI宠物服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiPetServiceImpl implements AiPetService {

    private final AiPetMapper aiPetMapper;
    private final EightCharCalculator eightCharCalculator;
    private final PersonalityInitService personalityInitService;

    @Override
    @Transactional
    public AiPetInfoResponse createAiPet(Long userId, CreateAiPetRequest request) {
        log.info("创建AI宠物: userId={}, name={}, birthDatetime={}",
                 userId, request.getName(), request.getBirthDatetime());

        // 检查宠物数量上限（最多3个）
        int petCount = aiPetMapper.countByUserId(userId);
        if (petCount >= 3) {
            throw new BizException(ErrorCode.AI_PET_LIMIT_EXCEEDED, "已达到AI宠物数量上限（最多3个）");
        }

        // 计算八字
        EightCharResult eightCharResult = null;
        String mainElement = "木"; // 默认
        if (request.getAutoCalculateEightChar() != null && request.getAutoCalculateEightChar()) {
            eightCharResult = eightCharCalculator.calculate(request.getBirthDatetime());
            mainElement = eightCharResult.getMainElement();
        }

        // 初始化性格参数
        Map<String, Double> personalityMap = personalityInitService.initPersonality(mainElement);

        // 计算星座（基于公历出生日期，与八字独立）
        String zodiacSign = eightCharCalculator.calculateZodiacSign(request.getBirthDatetime());

        // 创建AI宠物
        AiPet aiPet = AiPet.builder()
                .userId(userId)
                .name(request.getName())
                .birthDatetime(request.getBirthDatetime())
                .eightChar(eightCharResult != null ? eightCharResult.getEightChar() : null)
                .mainElement(mainElement)
                .zodiacSign(zodiacSign)
                .rationality(personalityMap.getOrDefault("rationality", 0.5))
                .empathy(personalityMap.getOrDefault("empathy", 0.5))
                .humor(personalityMap.getOrDefault("humor", 0.5))
                .level(1)
                .experience(0)
                .status(1)
                .build();

        aiPetMapper.insert(aiPet);
        log.info("AI宠物创建成功: aiPetId={}, userId={}, mainElement={}",
                 aiPet.getId(), userId, mainElement);

        return convertToResponse(aiPet);
    }

    @Override
    public List<AiPet> getAiPetsByUserId(Long userId) {
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }

        return aiPetMapper.selectByUserId(userId);
    }

    @Override
    public AiPet getActiveAiPet(Long userId) {
        if (userId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户ID不能为空");
        }

        AiPet aiPet = aiPetMapper.selectActiveByUserId(userId);
        if (aiPet == null) {
            throw new BizException(ErrorCode.AI_PET_NOT_FOUND, "AI宠物不存在");
        }

        return aiPet;
    }

    @Override
    public AiPet getAiPetById(Long aiPetId) {
        if (aiPetId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "AI宠物ID不能为空");
        }

        AiPet aiPet = aiPetMapper.selectById(aiPetId);
        if (aiPet == null) {
            throw new BizException(ErrorCode.AI_PET_NOT_FOUND, "AI宠物不存在");
        }

        return aiPet;
    }

    @Override
    @Transactional
    public boolean updatePersonality(Long aiPetId, double rationalityDelta, double empathyDelta, double humorDelta) {
        if (aiPetId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "AI宠物ID不能为空");
        }

        AiPet aiPet = getAiPetById(aiPetId);
        Integer currentVersion = aiPet.getVersion();

        int updated = aiPetMapper.updatePersonalityWithVersion(
                aiPetId,
                rationalityDelta,
                empathyDelta,
                humorDelta,
                currentVersion
        );

        if (updated > 0) {
            log.info("AI性格更新成功: aiPetId={}, delta=({},{},{})",
                     aiPetId, rationalityDelta, empathyDelta, humorDelta);

            return true;
        } else {
            log.warn("AI性格更新失败（乐观锁冲突）: aiPetId={}, version={}",
                     aiPetId, currentVersion);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean addExperience(Long aiPetId, int experience) {
        if (aiPetId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "AI宠物ID不能为空");
        }

        if (experience <= 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "经验值必须大于0");
        }

        AiPet aiPet = getAiPetById(aiPetId);
        Integer currentVersion = aiPet.getVersion();

        int updated = aiPetMapper.incrementExperienceWithVersion(
                aiPetId,
                experience,
                currentVersion
        );

        if (updated > 0) {
            log.info("AI经验值增加成功: aiPetId={}, experience={}", aiPetId, experience);

            // 检查是否升级
            AiPet updatedAiPet = getAiPetById(aiPetId);
            if (updatedAiPet.getLevel() > aiPet.getLevel()) {
                log.info("AI宠物升级！aiPetId={}, {} -> {}",
                         aiPetId, aiPet.getLevel(), updatedAiPet.getLevel());
            }

            return true;
        } else {
            log.warn("AI经验值增加失败（乐观锁冲突）: aiPetId={}, version={}",
                     aiPetId, currentVersion);
            return false;
        }
    }

    @Override
    public boolean isAiPetOwnedByUser(Long aiPetId, Long userId) {
        if (aiPetId == null || userId == null) {
            return false;
        }

        AiPet aiPet = aiPetMapper.selectById(aiPetId);
        return aiPet != null && aiPet.getUserId().equals(userId);
    }

    /**
     * 转换为响应DTO
     */
    @Override
    @Transactional
    public AiPetInfoResponse updateAiPet(Long userId, Long aiPetId, UpdateAiPetRequest request) {
        log.info("更新AI宠物: userId={}, aiPetId={}", userId, aiPetId);

        // 所有权校验
        if (!isAiPetOwnedByUser(aiPetId, userId)) {
            throw new BizException(ErrorCode.AI_PET_NOT_FOUND, "AI宠物不存在");
        }

        AiPet aiPet = getAiPetById(aiPetId);

        // 更新名称
        if (request.getName() != null && !request.getName().isBlank()) {
            aiPet.setName(request.getName());
        }

        // 更新出生时间（需要重新计算八字和五行）
        if (request.getBirthDatetime() != null && !request.getBirthDatetime().equals(aiPet.getBirthDatetime())) {
            aiPet.setBirthDatetime(request.getBirthDatetime());

            EightCharResult eightCharResult = eightCharCalculator.calculate(request.getBirthDatetime());
            String mainElement = eightCharResult.getMainElement();
            aiPet.setEightChar(eightCharResult.getEightChar());
            aiPet.setMainElement(mainElement);

            // 重新初始化性格参数
            Map<String, Double> personalityMap = personalityInitService.initPersonality(mainElement);
            aiPet.setPersonalityFromMap(personalityMap);

            // 重新计算星座
            String zodiacSign = eightCharCalculator.calculateZodiacSign(request.getBirthDatetime());
            aiPet.setZodiacSign(zodiacSign);

            log.info("AI宠物出生时间变更，重新计算八字: aiPetId={}, mainElement={}", aiPetId, mainElement);
        }

        aiPetMapper.updateById(aiPet);
        log.info("AI宠物更新成功: aiPetId={}", aiPetId);

        return convertToResponse(aiPet);
    }

    @Override
    public AiPetInfoResponse convertToResponse(AiPet aiPet) {
        Map<String, Double> personalityMap = aiPet.getPersonalityMap();

        Personality personality = Personality.builder()
                .rationality(personalityMap.getOrDefault("rationality", 0.5))
                .empathy(personalityMap.getOrDefault("empathy", 0.5))
                .humor(personalityMap.getOrDefault("humor", 0.5))
                .build();

        int nextLevelExp = (aiPet.getLevel() + 1) * 100;

        // 星座信息
        ZodiacSign zodiacSignEnum = ZodiacSign.fromCode(aiPet.getZodiacSign());

        return AiPetInfoResponse.builder()
                .id(aiPet.getId())
                .name(aiPet.getName())
                .birthDatetime(aiPet.getBirthDatetime())
                .eightChar(aiPet.getEightChar())
                .mainElement(aiPet.getMainElement())
                .mainElementDescription(AiPetInfoResponse.getElementDescription(aiPet.getMainElement()))
                .zodiacSign(aiPet.getZodiacSign())
                .zodiacSignName(zodiacSignEnum != null ? zodiacSignEnum.getChineseName() : null)
                .zodiacSignDescription(zodiacSignEnum != null ? zodiacSignEnum.getDescription() : null)
                .personality(personality)
                .level(aiPet.getLevel())
                .experience(aiPet.getExperience())
                .nextLevelExperience(nextLevelExp)
                .createdAt(aiPet.getCreatedAt().toString())
                .build();
    }
}
