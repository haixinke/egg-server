package com.aicompanion.integration;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.infrastructure.mapper.MemoryMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 测试记忆插入功能（不包含向量）
 */
@SpringBootTest(classes = TestConfig.class)
@ActiveProfiles("test-integration")
public class MemoryInsertTest {

    @Autowired
    private MemoryMapper memoryMapper;

    @Test
    @Transactional
    void testInsertMemoryWithoutVector() {
        // Given - 创建不带向量的记忆
        Memory memory = Memory.factMemory(12L, "测试", "测试记忆插入")
                .build();

        // When - 保存记忆
        memoryMapper.insert(memory);

        // Then - 验证保存成功
        assertThat(memory.getId()).isNotNull();
    }

    @Test
    @Transactional
    void testInsertMemoryWithNullVector() {
        // Given - 创建不带向量的记忆（向量为null）
        Memory memory = Memory.factMemory(12L, "测试", "测试记忆插入")
                .vectorEmbedding(null)
                .build();

        // When - 保存记忆
        memoryMapper.insert(memory);

        // Then - 验证保存成功
        assertThat(memory.getId()).isNotNull();
    }
}
