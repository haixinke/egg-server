package com.aicompanion.domain.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 知识数据 DTO（用于 JSON 映射）
 *
 * <p>对应 JSON 文件中的知识条目结构
 */
public record KnowledgeData(
    @JsonProperty("category") String category,
    @JsonProperty("subcategory") String subcategory,
    @JsonProperty("title") String title,
    @JsonProperty("content") String content,
    @JsonProperty("tags") String[] tags,
    @JsonProperty("reference") String reference
) {
    public KnowledgeData {
        // 验证必填字段
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("知识类别不能为空");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("知识内容不能为空");
        }
        if (tags == null || tags.length == 0) {
            throw new IllegalArgumentException("至少需要一个标签");
        }
    }
}
