package com.aicompanion.domain.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 创建知识请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateKnowledgeRequest {

    @NotBlank(message = "知识类别不能为空")
    @Size(max = 64, message = "知识类别长度不能超过64个字符")
    private String category;

    @Size(max = 64, message = "知识子类别长度不能超过64个字符")
    private String subcategory;

    @NotBlank(message = "知识标题不能为空")
    @Size(max = 256, message = "知识标题长度不能超过256个字符")
    private String title;

    @NotBlank(message = "知识内容不能为空")
    private String content;

    private String[] tags;

    @Size(max = 512, message = "引用来源长度不能超过512个字符")
    private String reference;
}
