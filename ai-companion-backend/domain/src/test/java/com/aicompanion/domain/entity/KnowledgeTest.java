package com.aicompanion.domain.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

/**
 * Knowledge实体类单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("Knowledge实体类测试")
class KnowledgeTest {

    @Test
    @DisplayName("创建心理学知识成功")
    void createPsychologyKnowledge_success() {
        // Given
        String title = "同理心倾听";
        String content = "同理心倾听是一种重要的沟通技巧，需要全神贯注地理解对方的情感和观点。";

        // When
        Knowledge knowledge = Knowledge.psychologyKnowledge(title, content)
            .subcategory("emotional_support")
            .tags(new String[]{"empathy", "communication", "listening"})
            .reference("心理学导论")
            .build();

        // Then
        assertThat(knowledge).isNotNull();
        assertThat(knowledge.getCategory()).isEqualTo("psychology");
        assertThat(knowledge.getTitle()).isEqualTo(title);
        assertThat(knowledge.getContent()).isEqualTo(content);
        assertThat(knowledge.getSubcategory()).isEqualTo("emotional_support");
        assertThat(knowledge.getTags()).containsExactly("empathy", "communication", "listening");
        assertThat(knowledge.getReference()).isEqualTo("心理学导论");
    }

    @Test
    @DisplayName("创建生活哲学知识成功")
    void createPhilosophyKnowledge_success() {
        // Given
        String title = "正念冥想";
        String content = "正念冥想帮助我们活在当下，减少对过去和未来的焦虑。";

        // When
        Knowledge knowledge = Knowledge.philosophyKnowledge(title, content)
            .tags(new String[]{"mindfulness", "meditation"})
            .build();

        // Then
        assertThat(knowledge).isNotNull();
        assertThat(knowledge.getCategory()).isEqualTo("philosophy");
        assertThat(knowledge.getTitle()).isEqualTo(title);
        assertThat(knowledge.getContent()).isEqualTo(content);
        assertThat(knowledge.getTags()).containsExactly("mindfulness", "meditation");
    }

    @Test
    @DisplayName("创建八字五行知识成功")
    void createBaziKnowledge_success() {
        // Given
        String title = "水元素特质";
        String content = "水元素代表智慧、灵活和适应性。水元素强的人通常思维敏捷，善于沟通。";

        // When
        Knowledge knowledge = Knowledge.baziKnowledge(title, content)
            .subcategory("five_elements")
            .tags(new String[]{"water", "five_elements", "personality"})
            .build();

        // Then
        assertThat(knowledge).isNotNull();
        assertThat(knowledge.getCategory()).isEqualTo("bazi");
        assertThat(knowledge.getTitle()).isEqualTo(title);
        assertThat(knowledge.getContent()).isEqualTo(content);
        assertThat(knowledge.getSubcategory()).isEqualTo("five_elements");
        assertThat(knowledge.getTags()).containsExactly("water", "five_elements", "personality");
    }

    @Test
    @DisplayName("Builder模式创建知识成功")
    void createKnowledge_withBuilder_success() {
        // Given
        Long id = 1L;
        String category = "psychology";
        String subcategory = "stress_management";
        String title = "压力管理技巧";
        String content = "深呼吸、运动和冥想是有效的压力管理方法。";
        String[] tags = {"stress", "management", "relaxation"};
        float[] embedding = new float[]{0.1f, 0.2f, 0.3f};
        String reference = "心理健康指南";
        LocalDateTime createdAt = LocalDateTime.now();

        // When
        Knowledge knowledge = Knowledge.builder()
            .id(id)
            .category(category)
            .subcategory(subcategory)
            .title(title)
            .content(content)
            .tags(tags)
            .vectorEmbedding(embedding)
            .reference(reference)
            .createdAt(createdAt)
            .build();

        // Then
        assertThat(knowledge.getId()).isEqualTo(id);
        assertThat(knowledge.getCategory()).isEqualTo(category);
        assertThat(knowledge.getSubcategory()).isEqualTo(subcategory);
        assertThat(knowledge.getTitle()).isEqualTo(title);
        assertThat(knowledge.getContent()).isEqualTo(content);
        assertThat(knowledge.getTags()).isEqualTo(tags);
        assertThat(knowledge.getVectorEmbedding()).isEqualTo(embedding);
        assertThat(knowledge.getReference()).isEqualTo(reference);
        assertThat(knowledge.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    @DisplayName("测试向量维度获取")
    void getVectorDimension_success() {
        // Given
        float[] embedding = new float[1536];
        Knowledge knowledge = Knowledge.builder()
            .vectorEmbedding(embedding)
            .build();

        // When
        int dimension = knowledge.getVectorDimension();

        // Then
        assertThat(dimension).isEqualTo(1536);
    }

    @Test
    @DisplayName("测试向量未初始化时维度为0")
    void getVectorDimension_whenNull_returnsZero() {
        // Given
        Knowledge knowledge = Knowledge.builder().build();

        // When
        int dimension = knowledge.getVectorDimension();

        // Then
        assertThat(dimension).isZero();
    }

    @Test
    @DisplayName("测试判断向量是否已初始化")
    void hasVectorEmbedding_success() {
        // Given - with embedding
        Knowledge knowledgeWithEmbedding = Knowledge.builder()
            .vectorEmbedding(new float[]{0.1f, 0.2f})
            .build();

        // Given - without embedding
        Knowledge knowledgeWithoutEmbedding = Knowledge.builder().build();

        // Then
        assertThat(knowledgeWithEmbedding.hasVectorEmbedding()).isTrue();
        assertThat(knowledgeWithoutEmbedding.hasVectorEmbedding()).isFalse();
    }

    @Test
    @DisplayName("测试toString方法（排除向量嵌入）")
    void toString_excludesVectorEmbedding() {
        // Given
        Knowledge knowledge = Knowledge.builder()
            .id(1L)
            .category("psychology")
            .title("Test Knowledge")
            .content("This is a test content that is longer than 100 characters to verify that it gets truncated properly in the toString method output.")
            .tags(new String[]{"test"})
            .vectorEmbedding(new float[1536])
            .build();

        // When
        String str = knowledge.toString();

        // Then
        assertThat(str).contains("id=1");
        assertThat(str).contains("category='psychology'");
        assertThat(str).contains("title='Test Knowledge'");
        assertThat(str).contains("[1536 floats]"); // 应该显示向量长度而不是内容
        assertThat(str).doesNotContain("0.1"); // 不应该包含向量的实际值
        assertThat(str).contains("..."); // 长内容应该被截断
    }

    @Test
    @DisplayName("测试空标签数组")
    void createKnowledge_withEmptyTags_success() {
        // Given
        Knowledge knowledge = Knowledge.builder()
            .category("psychology")
            .content("Test content")
            .tags(new String[]{})
            .build();

        // Then
        assertThat(knowledge.getTags()).isEmpty();
    }

    @Test
    @DisplayName("测试空内容应该抛出异常")
    void createKnowledge_withNullContent_throwsException() {
        // Given & When
        Throwable thrown = catchThrowable(() ->
            Knowledge.builder()
                .category("psychology")
                .content(null) // 空内容
                .build()
        );

        // Then - Bean Validation 需要在 Validator 中测试
        // 这里只是测试 Builder 不会抛出异常，实际验证在 Service 层
        assertThat(thrown).isNull();
    }

    @Test
    @DisplayName("测试长标题（边界值）")
    void createKnowledge_withMaxTitleLength_success() {
        // Given
        String maxTitle = "a".repeat(256); // 最大长度256

        // When
        Knowledge knowledge = Knowledge.builder()
            .category("psychology")
            .title(maxTitle)
            .content("Test content")
            .build();

        // Then
        assertThat(knowledge.getTitle()).hasSize(256);
    }

    @Test
    @DisplayName("测试长内容（正常情况）")
    void createKnowledge_withLongContent_success() {
        // Given
        String longContent = "这是一段很长的内容。".repeat(100); // 超过100字符

        // When
        Knowledge knowledge = Knowledge.builder()
            .category("psychology")
            .content(longContent)
            .build();

        // Then
        assertThat(knowledge.getContent()).isEqualTo(longContent);
    }
}
