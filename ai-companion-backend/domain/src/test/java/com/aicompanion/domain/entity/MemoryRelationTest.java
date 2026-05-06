package com.aicompanion.domain.entity;

import com.aicompanion.domain.enums.RelationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * MemoryRelation实体类单元测试
 *
 * @author AI Companion Team
 */
@DisplayName("MemoryRelation实体类测试")
class MemoryRelationTest {

    @Test
    @DisplayName("创建因果关系成功")
    void createCauseRelation_success() {
        Long sourceId = 1L;
        Long targetId = 2L;

        MemoryRelation relation = MemoryRelation.causeRelation(sourceId, targetId, "工作压力导致失眠")
            .build();

        assertThat(relation).isNotNull();
        assertThat(relation.getSourceMemoryId()).isEqualTo(sourceId);
        assertThat(relation.getTargetMemoryId()).isEqualTo(targetId);
        assertThat(relation.getRelationTypeEnum()).isEqualTo(RelationType.CAUSE);
        assertThat(relation.getReason()).isEqualTo("工作压力导致失眠");
        assertThat(relation.isValid()).isTrue();
    }

    @Test
    @DisplayName("创建时序关系成功")
    void createTemporalRelation_success() {
        Long sourceId = 1L;
        Long targetId = 2L;

        MemoryRelation relation = MemoryRelation.temporalRelation(sourceId, targetId, "先换工作再搬家")
            .build();

        assertThat(relation).isNotNull();
        assertThat(relation.getRelationTypeEnum()).isEqualTo(RelationType.TEMPORAL);
        assertThat(relation.getReason()).isEqualTo("先换工作再搬家");
        assertThat(relation.isValid()).isTrue();
    }

    @Test
    @DisplayName("创建实体关联成功")
    void createEntityRelation_success() {
        Long sourceId = 1L;
        Long targetId = 2L;

        MemoryRelation relation = MemoryRelation.entityRelation(sourceId, targetId, "都涉及妈妈")
            .build();

        assertThat(relation).isNotNull();
        assertThat(relation.getRelationTypeEnum()).isEqualTo(RelationType.ENTITY);
        assertThat(relation.getReason()).isEqualTo("都涉及妈妈");
        assertThat(relation.isValid()).isTrue();
    }

    @Test
    @DisplayName("验证关联有效性-有效关联")
    void isValid_validRelation() {
        MemoryRelation relation = MemoryRelation.builder()
            .sourceMemoryId(1L)
            .targetMemoryId(2L)
            .relationType(RelationType.CAUSE.getCode())
            .build();

        assertThat(relation.isValid()).isTrue();
    }

    @Test
    @DisplayName("验证关联有效性-源记忆和目标记忆相同")
    void isValid_sameMemoryIds() {
        MemoryRelation relation = MemoryRelation.builder()
            .sourceMemoryId(1L)
            .targetMemoryId(1L)
            .relationType(RelationType.CAUSE.getCode())
            .build();

        assertThat(relation.isValid()).isFalse();
    }

    @Test
    @DisplayName("验证关联有效性-源记忆ID为null")
    void isValid_nullSourceId() {
        MemoryRelation relation = MemoryRelation.builder()
            .sourceMemoryId(null)
            .targetMemoryId(2L)
            .relationType(RelationType.CAUSE.getCode())
            .build();

        assertThat(relation.isValid()).isFalse();
    }

    @Test
    @DisplayName("验证关联有效性-目标记忆ID为null")
    void isValid_nullTargetId() {
        MemoryRelation relation = MemoryRelation.builder()
            .sourceMemoryId(1L)
            .targetMemoryId(null)
            .relationType(RelationType.TEMPORAL.getCode())
            .build();

        assertThat(relation.isValid()).isFalse();
    }

    @Test
    @DisplayName("验证关联有效性-无效的关系类型")
    void isValid_invalidRelationType() {
        MemoryRelation relation = MemoryRelation.builder()
            .sourceMemoryId(1L)
            .targetMemoryId(2L)
            .relationType("invalid_type")
            .build();

        assertThat(relation.isValid()).isFalse();
    }

    @Test
    @DisplayName("获取关联摘要")
    void getSummary_success() {
        MemoryRelation relation = MemoryRelation.builder()
            .id(1L)
            .sourceMemoryId(10L)
            .targetMemoryId(20L)
            .relationType(RelationType.CAUSE.getCode())
            .reason("压力导致失眠")
            .build();

        String summary = relation.getSummary();

        assertThat(summary).contains("1");
        assertThat(summary).contains("10");
        assertThat(summary).contains("20");
        assertThat(summary).contains("cause");
        assertThat(summary).contains("压力导致失眠");
    }
}
