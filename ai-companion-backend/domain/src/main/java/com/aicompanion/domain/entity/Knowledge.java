package com.aicompanion.domain.entity;

import com.aicompanion.domain.handler.StringArrayTypeHandler;
import com.aicompanion.domain.handler.VectorTypeHandler;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 知识实体类
 *
 * 存储AI情感陪伴的知识库，包括情感心理学、生活哲学、八字五行等类别
 * 支持向量相似度搜索（使用pgvector扩展）
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "t_knowledge", autoResultMap = true)
public class Knowledge implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 知识类别（psychology/philosophy/bazi）
     */
    @TableField("category")
    @NotBlank(message = "知识类别不能为空")
    @Size(max = 64, message = "知识类别长度不能超过64")
    private String category;

    /**
     * 知识子类别
     */
    @TableField("subcategory")
    @Size(max = 64, message = "知识子类别长度不能超过64")
    private String subcategory;

    /**
     * 知识标题
     */
    @TableField("title")
    @Size(max = 256, message = "知识标题长度不能超过256")
    private String title;

    /**
     * 知识内容（详细描述）
     */
    @TableField("content")
    @NotBlank(message = "知识内容不能为空")
    private String content;

    /**
     * 标签数组
     */
    @TableField(value = "tags", typeHandler = StringArrayTypeHandler.class)
    private String[] tags;

    /**
     * 向量嵌入（1536维向量）
     * 用于语义相似度搜索（pgvector）
     *
     * 注意：在Java中使用float[]存储，
     * 在Mapper层通过自定义类型处理器转换为PostgreSQL的VECTOR类型
     */
    @TableField(value = "vector_embedding", typeHandler = VectorTypeHandler.class)
    private float[] vectorEmbedding;

    /**
     * 知识来源引用
     */
    @TableField("reference")
    @Size(max = 512, message = "引用来源长度不能超过512")
    private String reference;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取向量嵌入的维度
     *
     * @return 向量维度，如果向量未初始化返回0
     */
    public int getVectorDimension() {
        if (vectorEmbedding == null) {
            return 0;
        }
        return vectorEmbedding.length;
    }

    /**
     * 判断向量是否已初始化
     *
     * @return true-向量已初始化，false-向量未初始化
     */
    public boolean hasVectorEmbedding() {
        return vectorEmbedding != null && vectorEmbedding.length > 0;
    }

    /**
     * 获取标签数量
     *
     * @return 标签数量，如果标签未初始化返回0
     */
    public int getTagCount() {
        if (tags == null) {
            return 0;
        }
        return tags.length;
    }

    /**
     * 判断是否包含指定标签
     *
     * @param tag 标签名称
     * @return true-包含该标签，false-不包含
     */
    public boolean hasTag(String tag) {
        if (tags == null || tag == null) {
            return false;
        }
        return Arrays.asList(tags).contains(tag);
    }

    /**
     * 获取知识摘要（用于日志和调试）
     *
     * @return 知识摘要字符串
     */
    public String getSummary() {
        return String.format("Knowledge[id=%d, category=%s, title=%s, tags=%d]",
            id, category, title, getTagCount());
    }

    /**
     * 创建心理学知识的Builder辅助方法
     */
    public static KnowledgeBuilder psychologyKnowledge(String title, String content) {
        return Knowledge.builder()
            .category("psychology")
            .title(title)
            .content(content);
    }

    /**
     * 创建生活哲学的Builder辅助方法
     */
    public static KnowledgeBuilder philosophyKnowledge(String title, String content) {
        return Knowledge.builder()
            .category("philosophy")
            .title(title)
            .content(content);
    }

    /**
     * 创建八字五行知识的Builder辅助方法
     */
    public static KnowledgeBuilder baziKnowledge(String title, String content) {
        return Knowledge.builder()
            .category("bazi")
            .title(title)
            .content(content);
    }

    /**
     * 重写toString方法，排除向量嵌入字段以提高可读性
     */
    @Override
    public String toString() {
        return "Knowledge{" +
            "id=" + id +
            ", category='" + category + '\'' +
            ", subcategory='" + subcategory + '\'' +
            ", title='" + title + '\'' +
            ", content='" + (content != null && content.length() > 100 ?
                content.substring(0, 100) + "..." : content) + '\'' +
            ", tags=" + Arrays.toString(tags) +
            ", vectorEmbedding=" + (vectorEmbedding != null ?
                "[" + vectorEmbedding.length + " floats]" : "null") +
            ", reference='" + reference + '\'' +
            ", createdAt=" + createdAt +
            '}';
    }
}
