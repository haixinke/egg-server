package com.aicompanion.api.controller;

import com.aicompanion.api.dto.ApiResponse;
import com.aicompanion.application.service.knowledge.KnowledgeService;
import com.aicompanion.application.service.knowledge.KnowledgeService.KnowledgePageResult;
import com.aicompanion.domain.dto.request.CreateKnowledgeRequest;
import com.aicompanion.domain.dto.request.UpdateKnowledgeRequest;
import com.aicompanion.domain.dto.response.KnowledgeVO;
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
import java.util.Map;

/**
 * 知识库控制器
 *
 * @author AI Companion Team
 */
@Slf4j
@RestController
@RequestMapping("/knowledge")
@RequiredArgsConstructor
@Validated
@Tag(name = "知识库管理", description = "知识库CRUD相关接口")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @GetMapping
    @Operation(summary = "查询知识列表", description = "分页查询知识库，支持按分类和关键词过滤")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listKnowledge(
            @Parameter(description = "知识分类") @RequestParam(value = "category", required = false) String category,
            @Parameter(description = "搜索关键词") @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size) {

        log.info("查询知识列表: category={}, keyword={}, page={}, size={}", category, keyword, page, size);

        try {
            KnowledgePageResult result = knowledgeService.list(category, keyword, page, size);
            return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "records", result.records(),
                    "total", result.total()
            )));
        } catch (BizException e) {
            log.error("查询知识列表失败: error={}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("查询知识列表异常", e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @GetMapping("/categories")
    @Operation(summary = "获取所有分类", description = "获取知识库所有分类")
    public ResponseEntity<ApiResponse<List<String>>> getCategories() {
        log.info("获取知识分类列表");

        try {
            List<String> categories = knowledgeService.getCategories();
            return ResponseEntity.ok(ApiResponse.success(categories));
        } catch (Exception e) {
            log.error("获取知识分类列表异常", e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取知识详情", description = "根据ID获取知识详情")
    public ResponseEntity<ApiResponse<KnowledgeVO>> getKnowledge(
            @PathVariable("id") Long id) {
        log.info("获取知识详情: id={}", id);

        try {
            KnowledgeVO knowledge = knowledgeService.getById(id);
            return ResponseEntity.ok(ApiResponse.success(knowledge));
        } catch (BizException e) {
            log.error("获取知识详情失败: id={}, error={}", id, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("获取知识详情异常: id={}", id, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PostMapping
    @Operation(summary = "创建知识", description = "创建新的知识条目")
    public ResponseEntity<ApiResponse<KnowledgeVO>> createKnowledge(
            @Valid @RequestBody CreateKnowledgeRequest request) {
        log.info("创建知识: category={}, title={}", request.getCategory(), request.getTitle());

        try {
            KnowledgeVO knowledge = knowledgeService.create(request);
            return ResponseEntity.ok(ApiResponse.success(knowledge));
        } catch (BizException e) {
            log.error("创建知识失败: error={}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("创建知识异常", e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新知识", description = "更新知识条目")
    public ResponseEntity<ApiResponse<KnowledgeVO>> updateKnowledge(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateKnowledgeRequest request) {
        log.info("更新知识: id={}", id);

        try {
            KnowledgeVO knowledge = knowledgeService.update(id, request);
            return ResponseEntity.ok(ApiResponse.success(knowledge));
        } catch (BizException e) {
            log.error("更新知识失败: id={}, error={}", id, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("更新知识异常: id={}", id, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除知识", description = "删除知识条目")
    public ResponseEntity<ApiResponse<Void>> deleteKnowledge(
            @PathVariable("id") Long id) {
        log.info("删除知识: id={}", id);

        try {
            knowledgeService.delete(id);
            return ResponseEntity.ok(ApiResponse.success(null));
        } catch (BizException e) {
            log.error("删除知识失败: id={}, error={}", id, e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("删除知识异常: id={}", id, e);
            return ResponseEntity.ok(ApiResponse.error(500, "系统异常"));
        }
    }
}
