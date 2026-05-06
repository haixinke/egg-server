package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 记忆提取器
 *
 * 使用LLM从对话中提取结构化记忆和记忆间的关联关系。
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@Primary
public class HybridMemoryExtractor implements MemoryExtractor {

    private final LLMAssistedExtractor llmAssistedExtractor;

    @Value("${memory.extraction.max-memories-per-turn:5}")
    private int maxMemoriesPerTurn;

    public HybridMemoryExtractor(LLMAssistedExtractor llmAssistedExtractor) {
        this.llmAssistedExtractor = llmAssistedExtractor;
    }

    @Override
    public List<Memory> extractMemories(Long aiPetId, String userMessage, String aiResponse) throws MemoryExtractionException {
        if (userMessage == null || userMessage.isBlank()) {
            return new ArrayList<>();
        }

        try {
            if (!llmAssistedExtractor.isAvailable()) {
                log.debug("[记忆提取] LLM不可用，跳过提取");
                return new ArrayList<>();
            }

            List<Memory> llmMemories = llmAssistedExtractor.extractMemories(aiPetId, userMessage, aiResponse);

            log.debug("[记忆提取] LLM提取了{}个记忆", llmMemories.size());
            if (log.isDebugEnabled() && !llmMemories.isEmpty()) {
                for (int i = 0; i < llmMemories.size(); i++) {
                    Memory m = llmMemories.get(i);
                    log.debug("[记忆提取] [{}] type={}, subject={}, importance={}",
                            i, m.getMemoryType(), m.getSubject(), m.getImportance());
                }
            }

            if (llmMemories.size() > maxMemoriesPerTurn) {
                llmMemories = llmMemories.subList(0, maxMemoriesPerTurn);
                log.debug("[记忆提取] 限数截断为{}条", maxMemoriesPerTurn);
            }

            log.info("[记忆提取] 最终提取了{}个记忆", llmMemories.size());
            return llmMemories;

        } catch (Exception e) {
            log.error("[记忆提取] 提取失败", e);
            throw MemoryExtractionException.extractionFailed("记忆提取失败", e);
        }
    }

    @Override
    public List<MemoryRelation> extractRelations(List<Memory> memories, List<Memory> existingMemories) throws MemoryExtractionException {
        log.debug("[关联提取] 开始: 新记忆{}条, 已有记忆{}条, available={}",
                memories != null ? memories.size() : 0,
                existingMemories != null ? existingMemories.size() : 0,
                llmAssistedExtractor.isAvailable());
        try {
            if (llmAssistedExtractor.isAvailable()) {
                return llmAssistedExtractor.extractRelations(memories, existingMemories);
            }
            log.debug("[关联提取] LLM不可用，跳过关联提取");
            return new ArrayList<>();

        } catch (Exception e) {
            log.error("[关联提取] 提取关联失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public boolean isAvailable() {
        return llmAssistedExtractor.isAvailable();
    }
}
