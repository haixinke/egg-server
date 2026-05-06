package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 知识搜索响应DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识搜索响应")
public class KnowledgeSearchResponse {

    @Schema(description = "搜索结果列表")
    private List<KnowledgeVO> results;

    @Schema(description = "结果总数", example = "5")
    private Integer total;

    @Schema(description = "实际使用的topK值", example = "5")
    private Integer topK;
}
