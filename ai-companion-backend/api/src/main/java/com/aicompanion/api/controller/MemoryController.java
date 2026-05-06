package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.memory.MemoryService;
import com.aicompanion.domain.dto.MemoryGraphVO;
import com.aicompanion.domain.dto.MemoryVO;
import com.aicompanion.domain.dto.response.PageResponse;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.exception.BizException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 记忆控制器
 *
 * 处理AI宠物记忆的搜索、查询、添加等操作
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/ai-pets")
@RequiredArgsConstructor
@Validated
@Tag(name = "记忆管理", description = "AI宠物记忆相关接口")
public class MemoryController {

    private final MemoryService memoryService;

    @GetMapping("/{id}/memories")
    @Operation(summary = "获取AI记忆列表", description = "分页获取AI宠物的记忆，支持按类型过滤，按时间倒序")
    public ResponseEntity<ApiResponse<PageResponse<MemoryVO>>> listMemories(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Parameter(description = "AI宠物ID") @PathVariable("id") Long aiPetId,
            @Parameter(description = "记忆类型（fact/emotion/event，可选）") @RequestParam(value = "type", required = false) String memoryType,
            @Parameter(description = "页码（从1开始）") @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "10") @Min(1) @Max(100) Integer size) {

        log.info("获取记忆列表请求: aiPetId={}, type={}, page={}, size={}", aiPetId, memoryType, page, size);

        if (memoryType != null && !MemoryType.isValid(memoryType)) {
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.MEMORY_INVALID_TYPE));
        }

        try {
            int total = memoryService.countMemories(aiPetId, memoryType);
            List<Memory> memories = memoryService.listMemoriesPaged(aiPetId, memoryType, page, size);

            List<MemoryVO> memoryVOList = memories.stream()
                    .map(MemoryVO::fromEntity)
                    .collect(Collectors.toList());

            PageResponse<MemoryVO> pageResponse = PageResponse.of(memoryVOList, total, page, size);
            return ResponseEntity.ok(ApiResponse.success(pageResponse));

        } catch (BizException e) {
            log.error("获取记忆列表失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取记忆列表异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping("/{id}/memories/search")
    @Operation(summary = "搜索AI记忆", description = "根据关键词向量搜索AI宠物的相关记忆，按相关度降序返回")
    public ResponseEntity<ApiResponse<List<MemoryVO>>> searchMemories(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Parameter(description = "AI宠物ID") @PathVariable("id") Long aiPetId,
            @Parameter(description = "搜索关键词") @RequestParam("query") String query,
            @Parameter(description = "记忆类型（fact/emotion/event，可选）") @RequestParam(value = "type", required = false) String memoryType) {

        log.info("搜索记忆请求: aiPetId={}, query={}, memoryType={}", aiPetId, query, memoryType);

        try {
            // 向量搜索，固定返回最多50条（按相关度排序）
            List<Memory> memories = memoryService.searchRelevantMemories(aiPetId, query, 50);

            // 如果指定了记忆类型，进行过滤
            if (memoryType != null && !memoryType.isBlank()) {
                memories = memories.stream()
                        .filter(m -> m.getMemoryType().equalsIgnoreCase(memoryType))
                        .collect(Collectors.toList());
            }

            // 转换为VO
            List<MemoryVO> memoryVOList = memories.stream()
                    .map(MemoryVO::fromEntity)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(memoryVOList));

        } catch (BizException e) {
            log.error("搜索记忆失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("搜索记忆异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @GetMapping("/{id}/memories/graph")
    @Operation(summary = "获取记忆图谱", description = "获取AI宠物的记忆关系图谱可视化数据")
    public ResponseEntity<ApiResponse<MemoryGraphVO>> getMemoryGraph(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Parameter(description = "AI宠物ID") @PathVariable("id") Long aiPetId) {

        log.info("获取记忆图谱请求: aiPetId={}", aiPetId);

        try {
            MemoryGraphVO graph = memoryService.getMemoryGraph(aiPetId);
            return ResponseEntity.ok(ApiResponse.success(graph));

        } catch (BizException e) {
            log.error("获取记忆图谱失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取记忆图谱异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    @PostMapping("/{id}/memories")
    @Operation(summary = "手动添加记忆", description = "手动为AI宠物添加一条记忆")
    public ResponseEntity<ApiResponse<MemoryVO>> addMemory(
            @RequestHeader(value = "X-User-Id") Long userId,
            @Parameter(description = "AI宠物ID") @PathVariable("id") Long aiPetId,
            @Valid @RequestBody AddMemoryRequest request) {

        log.info("手动添加记忆请求: aiPetId={}, memoryType={}, subject={}",
                aiPetId, request.memoryType(), request.subject());

        try {
            Memory memory = memoryService.addManualMemory(
                    aiPetId, request.memoryType(), request.subject(),
                    request.content(), request.importance());

            return ResponseEntity.ok(ApiResponse.success(MemoryVO.fromEntity(memory)));

        } catch (BizException e) {
            log.error("添加记忆失败: aiPetId={}, error={}", aiPetId, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("添加记忆异常: aiPetId={}", aiPetId, e);
            return ResponseEntity.ok(ApiResponse.error(ErrorCode.INTERNAL_ERROR));
        }
    }

    /**
     * 添加记忆请求DTO
     */
    public record AddMemoryRequest(
            String memoryType,
            String subject,
            String content,
            Double importance
    ) {}
}
