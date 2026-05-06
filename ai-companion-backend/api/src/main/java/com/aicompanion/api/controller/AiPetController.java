package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.AiPetService;
import com.aicompanion.domain.dto.request.CreateAiPetRequest;
import com.aicompanion.domain.dto.request.UpdateAiPetRequest;
import com.aicompanion.domain.dto.response.AiPetInfoResponse;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI宠物控制器
 *
 * 处理AI宠物创建、查询、更新等操作
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/ai-pets")
@RequiredArgsConstructor
@Tag(name = "AI宠物管理", description = "AI宠物相关接口")
public class AiPetController {

    private final AiPetService aiPetService;

    @GetMapping
    @Operation(summary = "获取AI宠物列表", description = "获取当前用户的所有AI宠物")
    public ResponseEntity<ApiResponse<List<AiPetInfoResponse>>> listAiPets(
            @RequestHeader(value = "X-User-Id") Long userId) {
        log.info("获取AI宠物列表: userId={}", userId);

        try {
            List<AiPet> pets = aiPetService.getAiPetsByUserId(userId);
            List<AiPetInfoResponse> responses = pets.stream()
                    .map(aiPetService::convertToResponse)
                    .toList();
            return ResponseEntity.ok(ApiResponse.success(responses));
        } catch (BizException e) {
            log.error("获取AI宠物列表失败: userId={}, error={}", userId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取AI宠物列表异常: userId={}", userId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PostMapping
    @Operation(summary = "创建AI宠物", description = "为当前用户创建一个AI宠物（最多3个）")
    public ResponseEntity<ApiResponse<AiPetInfoResponse>> createAiPet(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Valid @RequestBody CreateAiPetRequest request) {
        log.info("创建AI宠物请求: userId={}, name={}", userId, request.getName());

        try {
            AiPetInfoResponse petInfo = aiPetService.createAiPet(userId, request);
            return ResponseEntity.ok(ApiResponse.success(petInfo));
        } catch (BizException e) {
            log.error("创建AI宠物失败: userId={}, error={}", userId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("创建AI宠物异常: userId={}", userId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @GetMapping("/mine")
    @Operation(summary = "获取我的AI宠物（兼容路径）", description = "获取当前用户的第一个AI宠物")
    public ResponseEntity<ApiResponse<AiPetInfoResponse>> getMyAiPet(
            @RequestHeader(value = "X-User-Id") Long userId) {
        log.info("获取我的AI宠物（兼容路径）: userId={}", userId);

        try {
            AiPet aiPet = aiPetService.getActiveAiPet(userId);
            AiPetInfoResponse response = aiPetService.convertToResponse(aiPet);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (BizException e) {
            log.error("获取我的AI宠物失败: userId={}, error={}", userId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取我的AI宠物异常: userId={}", userId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @GetMapping("/{id}/personality")
    @Operation(summary = "获取AI性格详情", description = "获取指定AI宠物的性格详情")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPersonalityDetail(
            @RequestHeader(value = "X-User-Id") Long userId,
            @PathVariable("id") Long aiPetId) {
        log.info("获取AI性格详情: userId={}, aiPetId={}", userId, aiPetId);

        try {
            // 所有权校验
            if (!aiPetService.isAiPetOwnedByUser(aiPetId, userId)) {
                return ResponseEntity.ok(ApiResponse.error(ErrorCode.AI_PET_NOT_FOUND.getCode(), "AI宠物不存在"));
            }

            AiPet aiPet = aiPetService.getAiPetById(aiPetId);
            AiPetInfoResponse response = aiPetService.convertToResponse(aiPet);

            // 根据主五行生成五行分布
            Map<String, Double> elementTraits = new HashMap<>();
            String mainEn = aiPet.getMainElement();
            String[] allElements = {"metal", "wood", "water", "fire", "earth"};
            for (String elem : allElements) {
                double val = elem.equals(mainEn) ? 0.6 : 0.1;
                elementTraits.put(elem, val);
            }

            int nextLevelExp = (aiPet.getLevel() + 1) * 100;
            String growthStage = aiPet.getLevel() < 5 ? "萌芽期" :
                    aiPet.getLevel() < 10 ? "成长期" :
                    aiPet.getLevel() < 20 ? "成熟期" : "智者期";

            Map<String, Object> personalityDetail = new HashMap<>();
            personalityDetail.put("aiPetId", aiPet.getId());
            personalityDetail.put("mainElement", aiPet.getMainElement());
            personalityDetail.put("mainElementDescription", AiPetInfoResponse.getElementDescription(aiPet.getMainElement()));
            personalityDetail.put("eightChar", aiPet.getEightChar() != null ? aiPet.getEightChar() : "");
            personalityDetail.put("personality", response.getPersonality());
            personalityDetail.put("elementTraits", elementTraits);
            personalityDetail.put("level", aiPet.getLevel());
            personalityDetail.put("experience", aiPet.getExperience());
            personalityDetail.put("nextLevelExp", nextLevelExp);
            personalityDetail.put("growthStage", growthStage);

            return ResponseEntity.ok(ApiResponse.success(personalityDetail));
        } catch (BizException e) {
            log.error("获取AI性格详情失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取AI性格详情异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新AI宠物信息", description = "更新AI宠物信息（如名字、生日等）")
    public ResponseEntity<ApiResponse<AiPetInfoResponse>> updateAiPetInfo(
            @RequestHeader(value = "X-User-Id") Long userId,
            @PathVariable("id") Long aiPetId,
            @Valid @RequestBody UpdateAiPetRequest request) {
        log.info("更新AI宠物信息: userId={}, aiPetId={}", userId, aiPetId);

        try {
            AiPetInfoResponse response = aiPetService.updateAiPet(userId, aiPetId, request);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (BizException e) {
            log.error("更新AI宠物信息失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("更新AI宠物信息异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }
}
