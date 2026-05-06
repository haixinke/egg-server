package com.aicompanion.domain.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * KnowledgeData DTO 单元测试
 */
@DisplayName("KnowledgeData DTO 测试")
class KnowledgeDataTest {

    @Test
    @DisplayName("创建有效的知识数据")
    void createValidKnowledgeData() {
        String[] tags = {"empathy", "communication"};

        KnowledgeData data = new KnowledgeData(
            "psychology",
            "emotional_support",
            "同理心倾听",
            "积极倾听是理解他人情感的关键...",
            tags,
            "Psychology Today"
        );

        assertThat(data.category()).isEqualTo("psychology");
        assertThat(data.subcategory()).isEqualTo("emotional_support");
        assertThat(data.title()).isEqualTo("同理心倾听");
        assertThat(data.content()).isEqualTo("积极倾听是理解他人情感的关键...");
        assertThat(data.tags()).containsExactly("empathy", "communication");
        assertThat(data.reference()).isEqualTo("Psychology Today");
    }

    @Test
    @DisplayName("创建知识数据 - 可选字段为 null")
    void createKnowledgeDataWithOptionalNullFields() {
        KnowledgeData data = new KnowledgeData(
            "philosophy",
            null,  // subcategory 可选
            "正念冥想",
            "正念是一种专注于当下的实践...",
            new String[]{"mindfulness"},
            null  // reference 可选
        );

        assertThat(data.category()).isEqualTo("philosophy");
        assertThat(data.subcategory()).isNull();
        assertThat(data.reference()).isNull();
    }

    @Test
    @DisplayName("验证失败 - category 为 null")
    void validateFail_categoryNull() {
        assertThatThrownBy(() -> new KnowledgeData(
            null,
            "subcategory",
            "title",
            "content",
            new String[]{"tag"},
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("知识类别不能为空");
    }

    @Test
    @DisplayName("验证失败 - category 为空字符串")
    void validateFail_categoryBlank() {
        assertThatThrownBy(() -> new KnowledgeData(
            "   ",
            "subcategory",
            "title",
            "content",
            new String[]{"tag"},
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("知识类别不能为空");
    }

    @Test
    @DisplayName("验证失败 - content 为 null")
    void validateFail_contentNull() {
        assertThatThrownBy(() -> new KnowledgeData(
            "psychology",
            "subcategory",
            "title",
            null,
            new String[]{"tag"},
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("知识内容不能为空");
    }

    @Test
    @DisplayName("验证失败 - content 为空字符串")
    void validateFail_contentBlank() {
        assertThatThrownBy(() -> new KnowledgeData(
            "psychology",
            "subcategory",
            "title",
            "   ",
            new String[]{"tag"},
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("知识内容不能为空");
    }

    @Test
    @DisplayName("验证失败 - tags 为 null")
    void validateFail_tagsNull() {
        assertThatThrownBy(() -> new KnowledgeData(
            "psychology",
            "subcategory",
            "title",
            "content",
            null,
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("至少需要一个标签");
    }

    @Test
    @DisplayName("验证失败 - tags 为空数组")
    void validateFail_tagsEmpty() {
        assertThatThrownBy(() -> new KnowledgeData(
            "psychology",
            "subcategory",
            "title",
            "content",
            new String[0],
            "reference"
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("至少需要一个标签");
    }

    @Test
    @DisplayName("toString 方法测试")
    void testToString() {
        KnowledgeData data = new KnowledgeData(
            "bazi",
            "five_elements",
            "水元素特质",
            "水元素代表智慧与灵活...",
            new String[]{"bazi", "water"},
            "八字入门"
        );

        String str = data.toString();

        assertThat(str).contains("bazi");
        assertThat(str).contains("水元素特质");
    }
}
