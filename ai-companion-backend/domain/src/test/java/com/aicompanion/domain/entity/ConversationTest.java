package com.aicompanion.domain.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Conversation实体单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("Conversation实体测试")
class ConversationTest {

    @Nested
    @DisplayName("hasStoredEmotion 方法测试")
    class HasStoredEmotionTests {

        @Test
        @DisplayName("有缓存情绪类型时应返回true")
        void hasStoredEmotion_withType_shouldReturnTrue() {
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .latestEmotionType("happy")
                    .latestEmotionScore(new BigDecimal("0.8"))
                    .latestEmotionReason("用户很开心")
                    .latestEmotionUpdatedAt(LocalDateTime.now())
                    .build();

            assertThat(conversation.hasStoredEmotion()).isTrue();
        }

        @Test
        @DisplayName("无缓存情绪时应返回false")
        void hasStoredEmotion_withoutEmotion_shouldReturnFalse() {
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .build();

            assertThat(conversation.hasStoredEmotion()).isFalse();
        }

        @Test
        @DisplayName("仅有emotionType无updatedAt时应返回false")
        void hasStoredEmotion_typeOnlyWithoutTimestamp_shouldReturnFalse() {
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .latestEmotionType("sad")
                    .build();

            assertThat(conversation.hasStoredEmotion()).isFalse();
        }

        @Test
        @DisplayName("仅有updatedAt无emotionType时应返回false")
        void hasStoredEmotion_timestampOnlyWithoutType_shouldReturnFalse() {
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .latestEmotionUpdatedAt(LocalDateTime.now())
                    .build();

            assertThat(conversation.hasStoredEmotion()).isFalse();
        }
    }

    @Nested
    @DisplayName("情绪缓存字段测试")
    class EmotionFieldTests {

        @Test
        @DisplayName("应正确保存和读取情绪缓存字段")
        void emotionFields_shouldBeReadable() {
            LocalDateTime now = LocalDateTime.now();
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .userId(100L)
                    .aiPetId(200L)
                    .latestEmotionType("happy")
                    .latestEmotionScore(new BigDecimal("0.85"))
                    .latestEmotionReason("用户提到升职了")
                    .latestEmotionUpdatedAt(now)
                    .build();

            assertThat(conversation.getLatestEmotionType()).isEqualTo("happy");
            assertThat(conversation.getLatestEmotionScore()).isEqualByComparingTo(new BigDecimal("0.85"));
            assertThat(conversation.getLatestEmotionReason()).isEqualTo("用户提到升职了");
            assertThat(conversation.getLatestEmotionUpdatedAt()).isEqualTo(now);
        }

        @Test
        @DisplayName("情绪缓存字段默认值应为null")
        void emotionFields_defaultValues_shouldBeNull() {
            Conversation conversation = Conversation.builder()
                    .id(1L)
                    .build();

            assertThat(conversation.getLatestEmotionType()).isNull();
            assertThat(conversation.getLatestEmotionScore()).isNull();
            assertThat(conversation.getLatestEmotionReason()).isNull();
            assertThat(conversation.getLatestEmotionUpdatedAt()).isNull();
        }
    }
}
