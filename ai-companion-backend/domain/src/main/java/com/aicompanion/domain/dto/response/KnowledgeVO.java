package com.aicompanion.domain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 知识条目视图对象（VO）
 *
 * 用于API响应，不包含敏感信息（如向量嵌入）
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识条目视图对象")
public class KnowledgeVO {

    @Schema(description = "知识ID", example = "1")
    private Long id;

    @Schema(description = "知识类别（psychology/philosophy/bazi）", example = "psychology")
    private String category;

    @Schema(description = "知识子类别", example = "emotional_support")
    private String subcategory;

    @Schema(description = "知识标题", example = "同理心倾听")
    private String title;

    @Schema(description = "知识内容（详细描述）", example = "积极倾听包括...")
    private String content;

    @Schema(description = "标签数组", example = "[\"empathy\", \"communication\"]")
    private String[] tags;

    @Schema(description = "知识来源引用", example = "来源：心理学今日")
    private String reference;

    @Schema(description = "创建时间", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;

    /**
     * 从Knowledge实体转换为VO
     */
    public static KnowledgeVO from(com.aicompanion.domain.entity.Knowledge knowledge) {
        return KnowledgeVO.builder()
                .id(knowledge.getId())
                .category(knowledge.getCategory())
                .subcategory(knowledge.getSubcategory())
                .title(knowledge.getTitle())
                .content(knowledge.getContent())
                .tags(knowledge.getTags())
                .reference(knowledge.getReference())
                .createdAt(knowledge.getCreatedAt())
                .build();
    }
}
