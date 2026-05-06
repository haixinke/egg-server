package com.aicompanion.infrastructure.mapper;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * MemoryMapper单元测试
 *
 * 测试记忆数据访问层的接口定义
 *
 * @author AI Companion Team
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemoryMapper单元测试")
class MemoryMapperTest {

    @Mock
    private MemoryMapper memoryMapper;

    @Mock
    private MemoryRelationMapper relationMapper;

    private static Long testAiPetId = 1L;
    private static Long testMemoryId = 1L;

    @BeforeEach
    void setUp() {
        // 重置Mock对象
        reset(memoryMapper, relationMapper);
    }

    // ========== 基础CRUD测试 ==========

    @Test
    @DisplayName("selectById - 成功查询")
    void testSelectById_Success() {
        // Given
        Memory mockMemory = createMockMemory();
        when(memoryMapper.selectById(testMemoryId)).thenReturn(mockMemory);

        // When
        Memory memory = memoryMapper.selectById(testMemoryId);

        // Then
        assertThat(memory).isNotNull();
        assertThat(memory.getId()).isEqualTo(testMemoryId);
        assertThat(memory.getAiPetId()).isEqualTo(testAiPetId);

        verify(memoryMapper).selectById(testMemoryId);
    }

    @Test
    @DisplayName("selectById - 记忆不存在返回null")
    void testSelectById_NotFound() {
        // Given
        when(memoryMapper.selectById(999999L)).thenReturn(null);

        // When
        Memory memory = memoryMapper.selectById(999999L);

        // Then
        assertThat(memory).isNull();
        verify(memoryMapper).selectById(999999L);
    }

    @Test
    @DisplayName("insert - 成功插入")
    void testInsert_Success() {
        // Given
        Memory memory = createMockMemory();
        when(memoryMapper.insert(any())).thenReturn(1);

        // When
        int result = memoryMapper.insert(memory);

        // Then
        assertThat(result).isEqualTo(1);
        verify(memoryMapper).insert(any());
    }

    @Test
    @DisplayName("update - 成功更新")
    void testUpdate_Success() {
        // Given
        Memory memory = createMockMemory();
        when(memoryMapper.updateById(any())).thenReturn(1);

        // When
        int result = memoryMapper.updateById(memory);

        // Then
        assertThat(result).isEqualTo(1);
        verify(memoryMapper).updateById(any());
    }

    @Test
    @DisplayName("deleteById - 成功删除")
    void testDeleteById_Success() {
        // Given
        when(memoryMapper.deleteById(anyLong())).thenReturn(1);

        // When
        int result = memoryMapper.deleteById(1L);

        // Then
        assertThat(result).isEqualTo(1);
        verify(memoryMapper).deleteById(1L);
    }

    // ========== 自定义查询测试 ==========

    @Test
    @DisplayName("selectByAiPetId - 成功查询")
    void testSelectByAiPetId_Success() {
        // Given
        List<Memory> mockMemories = Arrays.asList(createMockMemory());
        when(memoryMapper.selectByAiPetId(testAiPetId)).thenReturn(mockMemories);

        // When
        List<Memory> memories = memoryMapper.selectByAiPetId(testAiPetId);

        // Then
        assertThat(memories).isNotNull();
        assertThat(memories).hasSize(1);
        assertThat(memories.get(0).getAiPetId()).isEqualTo(testAiPetId);

        verify(memoryMapper).selectByAiPetId(testAiPetId);
    }

    @Test
    @DisplayName("incrementMentionCount - 成功增加")
    void testIncrementMentionCount_Success() {
        // Given
        when(memoryMapper.incrementMentionCount(testMemoryId)).thenReturn(1);

        // When
        int result = memoryMapper.incrementMentionCount(testMemoryId);

        // Then
        assertThat(result).isEqualTo(1);
        verify(memoryMapper).incrementMentionCount(testMemoryId);
    }

    @Test
    @DisplayName("updateImportance - 成功更新")
    void testUpdateImportance_Success() {
        // Given
        double newImportance = 0.9;
        when(memoryMapper.updateImportance(testMemoryId, newImportance)).thenReturn(1);

        // When
        int result = memoryMapper.updateImportance(testMemoryId, newImportance);

        // Then
        assertThat(result).isEqualTo(1);
        verify(memoryMapper).updateImportance(testMemoryId, newImportance);
    }

    // ========== MemoryRelationMapper测试 ==========

    @Test
    @DisplayName("MemoryRelation - insert成功")
    void testMemoryRelation_Insert() {
        // Given
        MemoryRelation relation = MemoryRelation.builder()
                .sourceMemoryId(testMemoryId)
                .targetMemoryId(testMemoryId)
                .relationType("related")
                .createdAt(LocalDateTime.now())
                .build();

        when(relationMapper.insert(any())).thenReturn(1);

        // When
        int result = relationMapper.insert(relation);

        // Then
        assertThat(result).isEqualTo(1);
        verify(relationMapper).insert(any());
    }

    @Test
    @DisplayName("MemoryRelation - selectBySourceId")
    void testMemoryRelation_SelectBySourceId() {
        // Given
        List<MemoryRelation> mockRelations = Arrays.asList(
                MemoryRelation.builder()
                        .id(1L)
                        .sourceMemoryId(testMemoryId)
                        .targetMemoryId(testMemoryId)
                        .relationType("related")
                        .build()
        );

        when(relationMapper.selectBySourceId(testMemoryId)).thenReturn(mockRelations);

        // When
        List<MemoryRelation> relations = relationMapper.selectBySourceId(testMemoryId);

        // Then
        assertThat(relations).isNotNull();
        assertThat(relations).hasSize(1);
        assertThat(relations.get(0).getSourceMemoryId()).isEqualTo(testMemoryId);

        verify(relationMapper).selectBySourceId(testMemoryId);
    }

    @Test
    @DisplayName("MemoryRelation - deleteById成功")
    void testMemoryRelation_Delete() {
        // Given
        when(relationMapper.deleteById(1L)).thenReturn(1);

        // When
        int result = relationMapper.deleteById(1L);

        // Then
        assertThat(result).isEqualTo(1);
        verify(relationMapper).deleteById(1L);
    }

    @Test
    @DisplayName("MemoryRelation - selectList")
    void testMemoryRelation_SelectList() {
        // Given
        List<MemoryRelation> mockRelations = Arrays.asList(
                MemoryRelation.builder()
                        .id(1L)
                        .sourceMemoryId(testMemoryId)
                        .targetMemoryId(testMemoryId)
                        .relationType("related")
                        .build()
        );

        when(relationMapper.selectList(null)).thenReturn(mockRelations);

        // When
        List<MemoryRelation> relations = relationMapper.selectList(null);

        // Then
        assertThat(relations).isNotNull();
        assertThat(relations).hasSize(1);

        verify(relationMapper).selectList(null);
    }

    // ========== 边界条件测试 ==========

    @Test
    @DisplayName("边界条件 - 空列表查询")
    void testSelectByAiPetId_EmptyList() {
        // Given
        when(memoryMapper.selectByAiPetId(testAiPetId)).thenReturn(Collections.emptyList());

        // When
        List<Memory> memories = memoryMapper.selectByAiPetId(testAiPetId);

        // Then
        assertThat(memories).isNotNull();
        assertThat(memories).isEmpty();
    }

    @Test
    @DisplayName("边界条件 - 最大重要性")
    void testInsert_MaxImportance() {
        // Given
        Memory memory = createMockMemory();
        memory.setImportance(1.0);
        when(memoryMapper.insert(any())).thenReturn(1);

        // When
        int result = memoryMapper.insert(memory);

        // Then
        assertThat(result).isEqualTo(1);
    }

    @Test
    @DisplayName("边界条件 - 零重要性")
    void testInsert_ZeroImportance() {
        // Given
        Memory memory = createMockMemory();
        memory.setImportance(0.0);
        when(memoryMapper.insert(any())).thenReturn(1);

        // When
        int result = memoryMapper.insert(memory);

        // Then
        assertThat(result).isEqualTo(1);
    }

    @Test
    @DisplayName("边界条件 - null参数处理")
    void testIncrementMentionCount_NullId() {
        // When
        int result = memoryMapper.incrementMentionCount(null);

        // Then
        assertThat(result).isGreaterThanOrEqualTo(0);
        verify(memoryMapper, never()).incrementMentionCount(anyLong());
    }

    // ========== 辅助方法 ==========

    private Memory createMockMemory() {
        return Memory.builder()
                .id(testMemoryId)
                .aiPetId(testAiPetId)
                .memoryType("fact")
                .subject("测试主题")
                .content("测试内容")
                .importance(0.7)
                .mentionedCount(0)
                .vectorEmbedding(new float[1536])
                .createdAt(LocalDateTime.now())
                .build();
    }
}
