package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.application.service.llm.LLMMessage;
import com.aicompanion.application.service.llm.LLMProvider;
import com.aicompanion.application.service.llm.LLMRequest;
import com.aicompanion.application.service.llm.LLMResponse;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.enums.RelationType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM辅助记忆提取器
 *
 * 使用大语言模型从对话中同时提取结构化记忆和记忆间的关联关系。
 * 一次LLM调用完成两件事，不增加额外调用成本。
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class LLMAssistedExtractor implements MemoryExtractor {

    private final LLMProvider llmProvider;
    private final ObjectMapper objectMapper;

    /**
     * 缓存最近一次LLM提取的关联数据（content-based），供extractRelations使用
     */
    private final ThreadLocal<List<PendingRelation>> pendingRelations = new ThreadLocal<>();

    /**
     * LLM联合提取提示词：同时输出记忆和关联
     */
    private static final String EXTRACTION_PROMPT = """
            你是一个专业的记忆提取助手。请从以下对话中提取重要的结构化记忆，并识别记忆之间的关系。

            对话内容：
            用户：{userMessage}
            AI：{aiResponse}

            请严格按以下JSON格式返回：
            {
              "memories": [
                {
                  "subject": "记忆主题（简短）",
                  "content": "记忆内容（详细描述）",
                  "type": "记忆类型（fact/emotion/event）",
                  "importance": 0.5
                }
              ],
              "relations": [
                {
                  "source": 0,
                  "target": 1,
                  "type": "cause",
                  "reason": "原因简述"
                }
              ]
            }

            提取规则：
            1. fact：提取事实信息（姓名、年龄、职业、爱好、家庭情况等）
            2. emotion：提取情感信息（用户的情绪状态、情感表达）
            3. event：提取事件信息（发生的事情、经历的事件）

            关联规则：
            - source和target是memories数组的下标（从0开始）
            - type仅允许：cause（因果）、temporal（时序）、entity（同一实体/人/事）
            - reason必填，简要说明为什么建立这个关联
            - 最多输出3条关联，只建立确实有意义的关系
            - 如果记忆之间没有明确关系，返回空数组[]

            importance范围0.0-1.0，重要信息>0.7，一般信息0.4-0.7，次要信息<0.4
            只提取真正重要且值得长期记忆的信息，如果没有返回空memories和空relations
            必须严格返回JSON格式，不要包含其他文字
            """;

    public LLMAssistedExtractor(LLMProvider llmProvider, ObjectMapper objectMapper) {
        this.llmProvider = llmProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Memory> extractMemories(Long aiPetId, String userMessage, String aiResponse) throws MemoryExtractionException {
        List<Memory> memories = new ArrayList<>();

        // 清理上次缓存的关联
        pendingRelations.remove();

        if (userMessage == null || userMessage.isBlank()) {
            return memories;
        }

        if (!isAvailable()) {
            log.warn("LLM提取器不可用，跳过LLM辅助提取");
            return memories;
        }

        try {
            String prompt = EXTRACTION_PROMPT
                    .replace("{userMessage}", userMessage)
                    .replace("{aiResponse}", aiResponse != null ? aiResponse : "");

            LLMRequest request = LLMRequest.builder()
                    .model(null)
                    .messages(List.of(
                            LLMMessage.system("你是一个专业的记忆提取助手，严格返回JSON格式。"),
                            LLMMessage.user(prompt)
                    ))
                    .temperature(0.3)
                    .maxTokens(800)
                    .build();

            log.debug("[LLM提取] 调用联合提取，用户消息长度：{}", userMessage.length());

            LLMResponse response = llmProvider.chat(request);

            if (response == null || response.getContent() == null || response.getContent().isBlank()) {
                log.warn("LLM返回空响应");
                return memories;
            }

            String content = response.getContent().trim();
            log.debug("[LLM提取] 原始响应:\n{}", content);
            ExtractionResultDTO result = parseJointExtractionResult(aiPetId, content);

            memories = result.memories;
            // 缓存关联（内容引用）到ThreadLocal，供后续extractRelations使用
            pendingRelations.set(result.pendingRelations);

            log.debug("[LLM提取] 解析完成：{}个记忆，{}个关联，token：{}",
                    memories.size(), result.pendingRelations.size(),
                    response.getUsage() != null ? response.getUsage().getTotalTokens() : "N/A");

            return memories;

        } catch (MemoryExtractionException e) {
            throw e;
        } catch (Exception e) {
            log.error("LLM提取器提取记忆失败", e);
            throw MemoryExtractionException.llmError("LLM提取失败", e);
        }
    }

    @Override
    public List<MemoryRelation> extractRelations(List<Memory> memories, List<Memory> existingMemories) throws MemoryExtractionException {
        List<PendingRelation> pending = pendingRelations.get();
        pendingRelations.remove();

        if (pending == null || pending.isEmpty() || memories == null || memories.isEmpty()) {
            log.debug("[关联提取] 无待处理关联: pending={}, memories={}",
                    pending == null ? "null" : pending.size(),
                    memories == null ? "null" : memories.size());
            return new ArrayList<>();
        }

        // 构建内容→ID的查找表（新保存的记忆优先）
        var contentToId = new java.util.HashMap<String, Long>();
        for (Memory m : memories) {
            if (m.getId() != null && m.getContent() != null) {
                contentToId.put(m.getContent(), m.getId());
            }
        }
        if (existingMemories != null) {
            for (Memory m : existingMemories) {
                if (m.getId() != null && m.getContent() != null && !contentToId.containsKey(m.getContent())) {
                    contentToId.put(m.getContent(), m.getId());
                }
            }
        }
        log.debug("[关联提取] 内容→ID查找表大小: {}（新记忆{} + 已有记忆{}）",
                contentToId.size(), memories.size(),
                existingMemories != null ? existingMemories.size() : 0);

        List<MemoryRelation> relations = new ArrayList<>();
        for (PendingRelation pr : pending) {
            log.debug("[关联提取] 处理关联: type={}, reason={}, source_content={}, target_content={}",
                    pr.type(), pr.reason(), truncate(pr.sourceContent(), 40), truncate(pr.targetContent(), 40));
            Long sourceId = contentToId.get(pr.sourceContent());
            Long targetId = contentToId.get(pr.targetContent());
            log.debug("[关联提取] 内容匹配: source_content → id={}, target_content → id={}",
                    sourceId, targetId);

            if (sourceId == null) {
                log.warn("关联source记忆未找到，跳过: content={}", truncate(pr.sourceContent(), 30));
                continue;
            }
            if (targetId == null) {
                log.warn("关联target记忆未找到，跳过: content={}", truncate(pr.targetContent(), 30));
                continue;
            }
            if (sourceId.equals(targetId)) {
                log.warn("关联source和target相同，跳过: id={}", sourceId);
                continue;
            }
            if (!RelationType.isValid(pr.type)) {
                log.warn("无效的关联类型: {}", pr.type);
                continue;
            }

            relations.add(MemoryRelation.builder()
                    .sourceMemoryId(sourceId)
                    .targetMemoryId(targetId)
                    .relationType(pr.type)
                    .reason(pr.reason)
                    .build());
        }

        log.info("关联转换完成：pending={}，有效={}", pending.size(), relations.size());
        return relations;
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "null";
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...";
    }

    @Override
    public boolean isAvailable() {
        return llmProvider != null;
    }

    /**
     * 解析LLM联合提取的JSON响应
     */
    private ExtractionResultDTO parseJointExtractionResult(Long aiPetId, String jsonString) throws MemoryExtractionException {
        try {
            String cleanedJson = jsonString
                    .replaceAll("^```json\\s*", "")
                    .replaceAll("^```\\s*", "")
                    .replaceAll("\\s*```$", "")
                    .trim();

            if (cleanedJson.isEmpty() || cleanedJson.equals("{}") || cleanedJson.equals("[]")) {
                return new ExtractionResultDTO(new ArrayList<>(), new ArrayList<>());
            }

            JointExtractionDTO dto = objectMapper.readValue(cleanedJson, JointExtractionDTO.class);

            // 解析memories
            List<Memory> memories = new ArrayList<>();
            if (dto.memories != null) {
                for (ExtractedMemoryDTO memDto : dto.memories) {
                    Memory memory = createMemoryFromDTO(aiPetId, memDto);
                    if (memory != null) {
                        memories.add(memory);
                    }
                }
            }

            // 解析relations：立即将下标解析为内容引用（避免后续下标错位）
            List<PendingRelation> pending = new ArrayList<>();
            if (dto.relations != null && !dto.relations.isEmpty()) {
                log.debug("[LLM提取] LLM返回了{}条关联，开始解析", dto.relations.size());
                for (ExtractedRelationDTO relDto : dto.relations) {
                    if (relDto.source != null && relDto.target != null && relDto.type != null) {
                        // 校验下标范围
                        if (relDto.source >= 0 && relDto.source < memories.size()
                                && relDto.target >= 0 && relDto.target < memories.size()) {
                            String sourceContent = memories.get(relDto.source).getContent();
                            String targetContent = memories.get(relDto.target).getContent();
                            if (sourceContent != null && targetContent != null) {
                                log.debug("[LLM提取] 关联解析: [{}] → [{}], type={}, reason={}",
                                        relDto.source, relDto.target, relDto.type, relDto.reason);
                                pending.add(new PendingRelation(sourceContent, targetContent, relDto.type, relDto.reason));
                            } else {
                                log.warn("[LLM提取] 关联记忆content为null，跳过: source={}, target={}", relDto.source, relDto.target);
                            }
                        } else {
                            log.warn("[LLM提取] 关联下标越界，跳过: source={}, target={}, memories大小={}",
                                    relDto.source, relDto.target, memories.size());
                        }
                    }
                }
                // 最多保留3条
                if (pending.size() > 3) {
                    pending = pending.subList(0, 3);
                }
            }

            return new ExtractionResultDTO(memories, pending);

        } catch (Exception e) {
            log.error("解析LLM联合提取JSON失败：{}", jsonString.substring(0, Math.min(200, jsonString.length())), e);
            throw MemoryExtractionException.extractionFailed("解析LLM响应失败", e);
        }
    }

    private Memory createMemoryFromDTO(Long aiPetId, ExtractedMemoryDTO dto) {
        try {
            String typeCode = dto.getType();
            if (typeCode == null || typeCode.isBlank()) {
                typeCode = "fact";
            }

            MemoryType memoryType;
            try {
                memoryType = MemoryType.fromCode(typeCode);
            } catch (IllegalArgumentException e) {
                log.warn("未知的记忆类型：{}，使用默认类型fact", typeCode);
                memoryType = MemoryType.FACT;
            }

            double importance = dto.getImportance();
            if (importance < 0.0) importance = 0.0;
            if (importance > 1.0) importance = 1.0;

            return Memory.builder()
                    .aiPetId(aiPetId)
                    .memoryType(memoryType.getCode())
                    .subject(dto.getSubject())
                    .content(dto.getContent())
                    .importance(importance)
                    .build();

        } catch (Exception e) {
            log.error("创建Memory实体失败：{}", dto, e);
            return null;
        }
    }

    // ========== 内部DTO ==========

    /** 联合提取响应 */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class JointExtractionDTO {
        private List<ExtractedMemoryDTO> memories;
        private List<ExtractedRelationDTO> relations;
    }

    /** 提取的记忆DTO */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class ExtractedMemoryDTO {
        private String subject;
        private String content;
        private String type;
        private double importance;
    }

    /** 提取的关联DTO（index-based） */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class ExtractedRelationDTO {
        private Integer source;
        private Integer target;
        private String type;
        private String reason;
    }

    /** 待转换的关联（内容引用，记忆入库后通过内容匹配转换为ID） */
    private record PendingRelation(String sourceContent, String targetContent, String type, String reason) {}

    /** 解析结果 */
    private record ExtractionResultDTO(List<Memory> memories, List<PendingRelation> pendingRelations) {}
}
