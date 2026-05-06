package com.aicompanion.domain.entity;

import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.enums.RelationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

/**
 * Memory实体类单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("Memory实体类测试")
class MemoryTest {

    @Test
    @DisplayName("创建事实记忆成功")
    void createFactMemory_success() {
        // Given
        Long aiPetId = 1L;
        String subject = "用户";
        String content = "用户叫张三，今年25岁";

        // When
        Memory memory = Memory.factMemory(aiPetId, subject, content)
            .build();

        // Then
        assertThat(memory).isNotNull();
        assertThat(memory.getAiPetId()).isEqualTo(aiPetId);
        assertThat(memory.getMemoryTypeEnum()).isEqualTo(MemoryType.FACT);
        assertThat(memory.getSubject()).isEqualTo(subject);
        assertThat(memory.getContent()).isEqualTo(content);
        assertThat(memory.isFact()).isTrue();
        assertThat(memory.isEmotion()).isFalse();
        assertThat(memory.isEvent()).isFalse();
        assertThat(memory.getImportance()).isEqualTo(0.5);
        assertThat(memory.getMentionedCount()).isZero();
    }

    @Test
    @DisplayName("创建情感记忆成功")
    void createEmotionMemory_success() {
        // Given
        Long aiPetId = 1L;
        String subject = "工作压力";
        String content = "用户因为工作压力大感到焦虑";

        // When
        Memory memory = Memory.emotionMemory(aiPetId, subject, content)
            .build();

        // Then
        assertThat(memory).isNotNull();
        assertThat(memory.getMemoryTypeEnum()).isEqualTo(MemoryType.EMOTION);
        assertThat(memory.isEmotion()).isTrue();
        assertThat(memory.isFact()).isFalse();
        assertThat(memory.getImportance()).isEqualTo(0.6);
    }

    @Test
    @DisplayName("创建事件记忆成功")
    void createEventMemory_success() {
        // Given
        Long aiPetId = 1L;
        String subject = "面试经历";
        String content = "用户昨天去参加了公司的面试";

        // When
        Memory memory = Memory.eventMemory(aiPetId, subject, content)
            .build();

        // Then
        assertThat(memory).isNotNull();
        assertThat(memory.getMemoryTypeEnum()).isEqualTo(MemoryType.EVENT);
        assertThat(memory.isEvent()).isTrue();
        assertThat(memory.getImportance()).isEqualTo(0.7);
    }

    @Test
    @DisplayName("增加提及次数成功")
    void incrementMentionCount_success() {
        // Given
        Memory memory = Memory.builder()
            .mentionedCount(5)
            .build();

        // When
        memory.incrementMentionCount(3);

        // Then
        assertThat(memory.getMentionedCount()).isEqualTo(8);
        assertThat(memory.getLastMentionedAt()).isNotNull();
    }

    @Test
    @DisplayName("增加提及次数-从null开始")
    void incrementMentionCount_fromNull() {
        // Given
        Memory memory = Memory.builder()
            .mentionedCount(null)
            .build();

        // When
        memory.incrementMentionCount(1);

        // Then
        assertThat(memory.getMentionedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("更新重要性-正常范围")
    void updateImportance_normalRange() {
        // Given
        Memory memory = Memory.builder()
            .importance(0.5)
            .build();

        // When
        memory.updateImportance(0.8);

        // Then
        assertThat(memory.getImportance()).isEqualTo(0.8);
    }

    @Test
    @DisplayName("更新重要性-超出上限自动限制")
    void updateImportance_exceedsMax() {
        // Given
        Memory memory = Memory.builder()
            .importance(0.5)
            .build();

        // When
        memory.updateImportance(1.5);

        // Then
        assertThat(memory.getImportance()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("更新重要性-低于下限自动限制")
    void updateImportance_belowMin() {
        // Given
        Memory memory = Memory.builder()
            .importance(0.5)
            .build();

        // When
        memory.updateImportance(-0.5);

        // Then
        assertThat(memory.getImportance()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("计算时间衰减后的重要性")
    void calculateDecayedImportance_success() {
        // Given
        Memory memory = Memory.builder()
            .importance(0.8)
            .createdAt(LocalDateTime.now().minusDays(7)) // 7天前
            .build();

        // When
        double decayedImportance = memory.calculateDecayedImportance();

        // Then
        // 7天后衰减因子约为 e^(-7/7) = e^(-1) ≈ 0.368
        // 0.8 * 0.368 ≈ 0.294
        assertThat(decayedImportance).isLessThan(0.8);
        assertThat(decayedImportance).isGreaterThan(0.2);
    }

    @Test
    @DisplayName("设置向量嵌入")
    void setVectorEmbedding_success() {
        // Given
        Memory memory = Memory.builder().build();
        float[] vector = new float[1536];
        vector[0] = 0.1f;
        vector[1] = 0.2f;

        // When
        memory.setVectorEmbedding(vector);

        // Then
        assertThat(memory.hasVectorEmbedding()).isTrue();
        assertThat(memory.getVectorDimension()).isEqualTo(1536);
        assertThat(memory.getVectorEmbedding()[0]).isEqualTo(0.1f);
    }

    @Test
    @DisplayName("获取记忆摘要")
    void getSummary_success() {
        // Given
        Memory memory = Memory.builder()
            .id(1L)
            .memoryType(MemoryType.FACT.getCode())
            .subject("用户")
            .importance(0.8)
            .build();

        // When
        String summary = memory.getSummary();

        // Then
        assertThat(summary).contains("1");
        assertThat(summary).contains("fact");
        assertThat(summary).contains("用户");
        assertThat(summary).contains("0.80");
    }
}
