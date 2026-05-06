package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 记忆提取结果
 *
 * 封装提取的记忆和关联
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExtractionResult {

    /**
     * 提取的记忆列表
     */
    @Builder.Default
    private List<Memory> memories = new ArrayList<>();

    /**
     * 提取的记忆关联列表
     */
    @Builder.Default
    private List<MemoryRelation> relations = new ArrayList<>();

    /**
     * 是否有提取结果
     *
     * @return true如果有记忆或关联，false如果都为空
     */
    public boolean hasResults() {
        return !memories.isEmpty() || !relations.isEmpty();
    }

    /**
     * 添加记忆
     *
     * @param memory 记忆
     */
    public void addMemory(Memory memory) {
        if (this.memories == null) {
            this.memories = new ArrayList<>();
        }
        this.memories.add(memory);
    }

    /**
     * 添加关联
     *
     * @param relation 关联
     */
    public void addRelation(MemoryRelation relation) {
        if (this.relations == null) {
            this.relations = new ArrayList<>();
        }
        this.relations.add(relation);
    }

    /**
     * 创建空结果
     *
     * @return 空的提取结果
     */
    public static ExtractionResult empty() {
        return new ExtractionResult();
    }
}
