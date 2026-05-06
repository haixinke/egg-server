package com.aicompanion.domain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 知识搜索请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Schema(description = "知识搜索请求")
public class KnowledgeSearchRequest {

    @Schema(description = "搜索查询内容（必填）", required = true, example = "如何缓解焦虑")
    @NotBlank(message = "查询内容不能为空")
    @Size(max = 500, message = "查询内容长度不能超过500")
    private String query;

    @Schema(description = "知识类别过滤（可选）", example = "psychology")
    @Size(max = 64, message = "类别长度不能超过64")
    private String category;

    @Schema(description = "标签过滤（可选，多个标签用逗号分隔）", example = "empathy,communication")
    @Size(max = 256, message = "标签过滤长度不能超过256")
    private String tags;

    @Schema(description = "返回结果数量（默认5，最大20）", example = "5")
    @Min(value = 1, message = "返回结果数量最小为1")
    @Max(value = 20, message = "返回结果数量最大为20")
    private Integer topK = 5;
}
