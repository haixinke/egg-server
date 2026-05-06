package com.aicompanion.application.service.memory;

import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.application.service.memory.extraction.MemoryExtractionException;
import com.aicompanion.application.service.memory.extraction.MemoryExtractor;
import com.aicompanion.application.service.memory.retrieval.MemoryRetrievalException;
import com.aicompanion.application.service.memory.retrieval.MemoryRetrievalService;
import com.aicompanion.domain.dto.MemoryEdgeVO;
import com.aicompanion.domain.dto.MemoryGraphVO;
import com.aicompanion.domain.dto.MemoryNodeVO;
import com.aicompanion.domain.dto.MemoryVO;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.enums.RelationType;
import com.aicompanion.infrastructure.mapper.MemoryMapper;
import com.aicompanion.infrastructure.mapper.MemoryRelationMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 记忆管理服务实现
 *
 * 记忆系统的门面服务，整合记忆提取、检索、嵌入等功能
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class MemoryServiceImpl implements MemoryService {

    private final MemoryExtractor memoryExtractor;
    private final MemoryRetrievalService retrievalService;
    private final EmbeddingService embeddingService;
    private final MemoryMapper memoryMapper;
    private final MemoryRelationMapper relationMapper;

    // Metrics
    private final Counter extractionSuccessCounter;
    private final Counter extractionFailureCounter;
    private final Timer retrievalTimer;
    private final Counter embeddingCallCounter;
    private final Timer embeddingTimer;

    public MemoryServiceImpl(
            MemoryExtractor memoryExtractor,
            MemoryRetrievalService retrievalService,
            EmbeddingService embeddingService,
            MemoryMapper memoryMapper,
            MemoryRelationMapper relationMapper,
            MeterRegistry meterRegistry) {
        this.memoryExtractor = memoryExtractor;
        this.retrievalService = retrievalService;
        this.embeddingService = embeddingService;
        this.memoryMapper = memoryMapper;
        this.relationMapper = relationMapper;

        // Initialize Metrics
        this.extractionSuccessCounter = Counter.builder("memory.extraction.total")
                .tag("status", "success")
                .description("Total number of successful memory extractions")
                .register(meterRegistry);

        this.extractionFailureCounter = Counter.builder("memory.extraction.total")
                .tag("status", "failure")
                .description("Total number of failed memory extractions")
                .register(meterRegistry);

        this.retrievalTimer = Timer.builder("memory.retrieval.latency")
                .description("Memory retrieval latency")
                .register(meterRegistry);

        this.embeddingCallCounter = Counter.builder("memory.embedding.calls")
                .description("Total number of embedding API calls")
                .register(meterRegistry);

        this.embeddingTimer = Timer.builder("memory.embedding.latency")
                .description("Embedding API call latency")
                .register(meterRegistry);
    }

    @Override
    public void extractAndSaveMemories(Long aiPetId, Long conversationId, String userMessage, String aiResponse) {
        log.info("开始提取并保存记忆: aiPetId={}, conversationId={}", aiPetId, conversationId);

        try {
            // 1. 提取记忆
            List<Memory> memories = memoryExtractor.extractMemories(aiPetId, userMessage, aiResponse);
            if (memories == null || memories.isEmpty()) {
                log.debug("[DEBUG] 异步记忆提取: 未提取到记忆, aiPetId={}, userMessage={}", aiPetId, userMessage);
                return;
            }

            if (log.isDebugEnabled()) {
                log.debug("[DEBUG] ===== 异步记忆提取结果({}条) =====", memories.size());
                for (int i = 0; i < memories.size(); i++) {
                    Memory m = memories.get(i);
                    log.debug("[DEBUG] [提取记忆{}] type={}, subject={}, content={}, importance={}",
                            i, m.getMemoryType(), m.getSubject(), m.getContent(), m.getImportance());
                }
                log.debug("[DEBUG] ===== 异步记忆提取结束 =====");
            }

            // 2. 为每条记忆设置来源对话ID、批量生成向量嵌入并保存
            memories.forEach(m -> m.setConversationId(conversationId));

            try {
                // 批量生成向量嵌入（单次HTTP请求，替代逐条调用）
                String[] contents = memories.stream()
                        .map(Memory::getContent)
                        .toArray(String[]::new);
                float[][] embeddings = embeddingTimer.record(() -> {
                    embeddingCallCounter.increment();
                    return embeddingService.embedBatch(contents);
                });
                log.info("[PERF]     批量Embedding完成: {}条", embeddings.length);

                if (embeddings.length != memories.size()) {
                    log.error("Embedding数量({})与记忆数量({})不匹配，跳过所有记忆", embeddings.length, memories.size());
                    return;
                }

                for (int i = 0; i < memories.size(); i++) {
                    Memory memory = memories.get(i);
                    try {
                        memory.setVectorEmbedding(embeddings[i]);
                        log.debug("生成向量嵌入成功: dimension={}, content_preview={}",
                                embeddings[i].length,
                                memory.getContent().substring(0, Math.min(20, memory.getContent().length())));

                        memoryMapper.insert(memory);
                        log.debug("保存记忆成功: id={}, type={}, content={}",
                                memory.getId(), memory.getMemoryType(), memory.getContent());

                    } catch (Exception e) {
                        log.error("保存记忆失败，跳过此记忆: content={}, error={}",
                                memory.getContent(), e.getMessage(), e);
                    }
                }
            } catch (EmbeddingException e) {
                log.error("批量生成向量嵌入失败，跳过所有记忆: error={}", e.getMessage());
            }

            // 3. 提取并保存记忆关系（LLM关联仅引用本次新提取的记忆，无需查询存量记忆）
            try {
                log.debug("[关联保存] 开始提取关联: 新记忆{}条", memories.size());
                List<MemoryRelation> relations = memoryExtractor.extractRelations(memories, List.of());
                log.info("[关联保存] 关联提取结果: {}条", relations != null ? relations.size() : 0);

                if (relations != null && !relations.isEmpty()) {
                    for (MemoryRelation relation : relations) {
                        try {
                            relationMapper.insert(relation);
                            log.info("[关联保存] 保存成功: source={}, target={}, type={}, reason={}",
                                    relation.getSourceMemoryId(), relation.getTargetMemoryId(),
                                    relation.getRelationType(), relation.getReason());
                        } catch (Exception e) {
                            log.error("[关联保存] 保存失败: source={}, target={}, error={}",
                                    relation.getSourceMemoryId(), relation.getTargetMemoryId(),
                                    e.getMessage(), e);
                        }
                    }
                } else {
                    log.debug("[关联保存] 未提取到关联关系");
                }
            } catch (Exception e) {
                log.error("提取或保存记忆关系失败: aiPetId={}, error={}", aiPetId, e.getMessage(), e);
            }

            log.info("记忆提取并保存完成: aiPetId={}, count={}", aiPetId, memories.size());
            extractionSuccessCounter.increment();

        } catch (MemoryExtractionException e) {
            log.error("提取记忆失败: aiPetId={}, error={}", aiPetId, e.getMessage(), e);
            extractionFailureCounter.increment();
            throw e;
        } catch (Exception e) {
            log.error("提取并保存记忆时发生未知错误: aiPetId={}, error={}", aiPetId, e.getMessage(), e);
            extractionFailureCounter.increment();
            throw MemoryExtractionException.extractionFailed("提取并保存记忆失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Memory> searchRelevantMemories(Long aiPetId, String query, int topK) {
        // 参数校验
        if (aiPetId == null || !StringUtils.hasText(query) || topK <= 0) {
            log.debug("搜索参数无效: aiPetId={}, query={}, topK={}", aiPetId, query, topK);
            return Collections.emptyList();
        }

        try {
            log.debug("搜索相关记忆: aiPetId={}, query={}, topK={}", aiPetId, query, topK);
            List<Memory> directMemories = retrievalTimer.record(() ->
                    retrievalService.hybridSearch(aiPetId, query, topK)
            );

            // 1-hop关联扩展：查找命中记忆的关联邻居
            List<Memory> expandedMemories = expandWithRelations(directMemories, 5);

            log.debug("搜索完成: direct={}, expanded={}", directMemories.size(), expandedMemories.size());
            return expandedMemories;

        } catch (MemoryRetrievalException e) {
            log.error("搜索记忆失败: aiPetId={}, query={}, error={}", aiPetId, query, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 对检索结果进行1-hop关联扩展
     * 查找命中记忆的关联邻居，补充到结果中
     */
    private List<Memory> expandWithRelations(List<Memory> directMemories, int maxExpansion) {
        if (directMemories == null || directMemories.isEmpty()) {
            return directMemories;
        }

        try {
            List<Long> directIds = directMemories.stream()
                    .map(Memory::getId)
                    .filter(id -> id != null)
                    .toList();

            if (directIds.isEmpty()) {
                return directMemories;
            }

            // 批量查询1-hop邻居
            List<Long> neighborIds = relationMapper.selectNeighborMemoryIdsBatch(directIds, maxExpansion);

            // 排除已在直接结果中的记忆
            Set<Long> directIdSet = new HashSet<>(directIds);
            List<Long> newNeighborIds = neighborIds.stream()
                    .filter(id -> !directIdSet.contains(id))
                    .toList();

            if (newNeighborIds.isEmpty()) {
                return directMemories;
            }

            // 查询邻居记忆详情
            List<Memory> neighborMemories = memoryMapper.selectBatchIds(newNeighborIds);
            log.debug("关联扩展: directIds={}, neighborIds={}, 新增={}",
                    directIds.size(), neighborIds.size(), neighborMemories.size());

            // 合并：direct在前，neighbor在后
            List<Memory> result = new ArrayList<>(directMemories);
            result.addAll(neighborMemories);
            return result;

        } catch (Exception e) {
            log.warn("关联扩展失败，返回直接检索结果: {}", e.getMessage());
            return directMemories;
        }
    }

    @Override
    public List<Memory> searchRelevantMemoriesWithEmbedding(Long aiPetId, String embeddingStr, int topK) {
        if (aiPetId == null || !StringUtils.hasText(embeddingStr) || topK <= 0) {
            log.debug("搜索参数无效: aiPetId={}, topK={}", aiPetId, topK);
            return Collections.emptyList();
        }

        try {
            log.debug("使用预计算向量搜索记忆: aiPetId={}, topK={}", aiPetId, topK);
            return retrievalTimer.record(() ->
                    retrievalService.searchByPrecomputedVector(aiPetId, embeddingStr, topK)
            );
        } catch (MemoryRetrievalException e) {
            log.error("预计算向量搜索记忆失败: aiPetId={}, error={}", aiPetId, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public void updateMemoryImportance(Long memoryId) {
        if (memoryId == null) {
            log.debug("memoryId为null，跳过更新");
            return;
        }

        try {
            // 查询记忆
            Memory memory = memoryMapper.selectById(memoryId);
            if (memory == null) {
                log.debug("记忆不存在: memoryId={}", memoryId);
                return;
            }

            // 计算新的重要性分数
            double newImportance = calculateImportance(memory);

            // 更新数据库
            int updated = memoryMapper.updateImportance(memoryId, newImportance);
            if (updated > 0) {
                log.debug("更新记忆重要性成功: memoryId={}, importance={}", memoryId, newImportance);
            } else {
                log.warn("更新记忆重要性失败: memoryId={}", memoryId);
            }

        } catch (Exception e) {
            log.error("更新记忆重要性时发生错误: memoryId={}, error={}", memoryId, e.getMessage(), e);
        }
    }

    @Override
    public void updateMentionCount(Long memoryId) {
        if (memoryId == null) {
            log.debug("memoryId为null，跳过更新");
            return;
        }

        try {
            int updated = memoryMapper.incrementMentionCount(memoryId);
            if (updated > 0) {
                log.debug("更新提及次数成功: memoryId={}", memoryId);
            } else {
                log.warn("更新提及次数失败（记忆可能不存在）: memoryId={}", memoryId);
            }

        } catch (Exception e) {
            log.error("更新提及次数时发生错误: memoryId={}, error={}", memoryId, e.getMessage(), e);
        }
    }

    @Override
    public MemoryGraphVO getMemoryGraph(Long aiPetId) {
        log.debug("获取记忆图谱: aiPetId={}", aiPetId);

        // 查询所有记忆
        List<Memory> memories = memoryMapper.selectByAiPetId(aiPetId);

        // 查询关系（直接使用按aiPetId查询的方法，避免全表扫描）
        List<MemoryRelation> relations = relationMapper.selectByAiPetId(aiPetId);

        // 构建节点和边
        List<MemoryNodeVO> nodes = memories.stream()
                .map(this::convertToNode)
                .collect(Collectors.toList());

        List<MemoryEdgeVO> edges = relations.stream()
                .map(this::convertToEdge)
                .collect(Collectors.toList());

        log.debug("记忆图谱构建完成: nodes={}, edges={}", nodes.size(), edges.size());

        return MemoryGraphVO.of(nodes, edges);
    }

    @Override
    public List<Memory> listMemories(Long aiPetId, String memoryType) {
        if (aiPetId == null) {
            return Collections.emptyList();
        }

        if (StringUtils.hasText(memoryType)) {
            return memoryMapper.selectByAiPetIdAndType(aiPetId, memoryType);
        }
        return memoryMapper.selectByAiPetId(aiPetId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Memory> listMemoriesPaged(Long aiPetId, String memoryType, int page, int size) {
        if (aiPetId == null) {
            return Collections.emptyList();
        }
        int offset = (page - 1) * size;
        if (StringUtils.hasText(memoryType)) {
            return memoryMapper.selectByAiPetIdAndTypePaged(aiPetId, memoryType, offset, size);
        }
        return memoryMapper.selectByAiPetIdPaged(aiPetId, offset, size);
    }

    @Override
    @Transactional(readOnly = true)
    public int countMemories(Long aiPetId, String memoryType) {
        if (aiPetId == null) {
            return 0;
        }
        if (StringUtils.hasText(memoryType)) {
            return memoryMapper.countByAiPetIdAndType(aiPetId, memoryType);
        }
        return memoryMapper.countByAiPetId(aiPetId);
    }

    @Override
    public boolean isAvailable() {
        boolean extractorAvailable = memoryExtractor.isAvailable();
        boolean retrievalAvailable = retrievalService.isAvailable();
        boolean embeddingAvailable = embeddingService.isAvailable();

        boolean available = extractorAvailable && retrievalAvailable && embeddingAvailable;
        log.debug("服务可用性检查: extractor={}, retrieval={}, embedding={}, overall={}",
                extractorAvailable, retrievalAvailable, embeddingAvailable, available);

        return available;
    }

    @Override
    public Memory addManualMemory(Long aiPetId, String memoryType, String subject, String content, Double importance) {
        log.info("手动添加记忆: aiPetId={}, type={}, subject={}", aiPetId, memoryType, subject);

        // 验证记忆类型
        MemoryType type = MemoryType.fromCode(memoryType);
        if (type == null) {
            throw new IllegalArgumentException("无效的记忆类型: " + memoryType);
        }

        // 创建记忆实体
        double finalImportance = (importance != null) ? importance : 0.5;
        Memory memory = Memory.builder()
                .aiPetId(aiPetId)
                .memoryType(type.getCode())
                .subject(subject)
                .content(content)
                .importance(finalImportance)
                .mentionedCount(0)
                .build();

        // 生成向量嵌入
        if (embeddingService.isAvailable()) {
            try {
                String embedText = StringUtils.hasText(subject) ? subject + " " + content : content;
                float[] embedding = embeddingService.embed(embedText);
                memory.setVectorEmbedding(embedding);
            } catch (Exception e) {
                log.warn("生成向量嵌入失败，记忆将保存但无向量: {}", e.getMessage());
            }
        }

        memoryMapper.insert(memory);
        log.info("手动添加记忆成功: memoryId={}, aiPetId={}, type={}", memory.getId(), aiPetId, memoryType);

        return memory;
    }

    /**
     * 计算重要性分数
     *
     * 公式：
     * - 基础重要性：0.5
     * - 提及加成：min(0.3, mentionedCount * 0.05)
     * - 时间衰减：exp(-daysSinceCreated / 7.0)
     * - 最终重要性：min(1.0, base + mentionBoost) * timeDecay
     *
     * @param memory 记忆对象
     * @return 计算后的重要性分数（0-1）
     */
    private double calculateImportance(Memory memory) {
        double baseImportance = 0.5;

        // 提及加成（最多0.3）
        int mentionedCount = memory.getMentionedCount();
        double mentionBoost = Math.min(0.3, mentionedCount * 0.05);

        // 时间衰减（7天半衰期）
        LocalDateTime createdAt = memory.getCreatedAt();
        long daysSinceCreated = createdAt != null ?
                ChronoUnit.DAYS.between(createdAt, LocalDateTime.now()) : 0;
        double timeDecay = Math.exp(-daysSinceCreated / 7.0);

        // 计算最终重要性
        double newImportance = Math.min(1.0, baseImportance + mentionBoost) * timeDecay;

        log.debug("计算重要性: memoryId={}, mentionedCount={}, daysSinceCreated={}, " +
                        "base={}, boost={}, decay={}, final={}",
                memory.getId(), mentionedCount, daysSinceCreated,
                baseImportance, mentionBoost, timeDecay, newImportance);

        return newImportance;
    }

    /**
     * 将Memory转换为MemoryNodeVO
     *
     * @param memory 记忆对象
     * @return 节点视图对象
     */
    private MemoryNodeVO convertToNode(Memory memory) {
        MemoryType type = memory.getMemoryTypeEnum();

        // 节点大小：根据重要性计算（20-60）
        int size = 20 + (int) (memory.getImportance() * 40);

        // 节点颜色：根据类型区分
        String color = getNodeColor(type);

        return MemoryNodeVO.builder()
                .id(memory.getId())
                .label(generateNodeLabel(memory))
                .memoryType(type)
                .subject(memory.getSubject())
                .content(memory.getContent())
                .importance(memory.getImportance())
                .createdAt(memory.getCreatedAt())
                .size(size)
                .color(color)
                .build();
    }

    /**
     * 将MemoryRelation转换为MemoryEdgeVO
     *
     * @param relation 记忆关系对象
     * @return 边视图对象
     */
    private MemoryEdgeVO convertToEdge(MemoryRelation relation) {
        RelationType type = relation.getRelationTypeEnum();

        return MemoryEdgeVO.builder()
                .id(relation.getId())
                .source(relation.getSourceMemoryId())
                .target(relation.getTargetMemoryId())
                .relationType(type)
                .label(getRelationLabel(type))
                .weight(1.0) // 默认权重
                .build();
    }

    /**
     * 生成节点标签（用于显示）
     *
     * @param memory 记忆对象
     * @return 节点标签
     */
    private String generateNodeLabel(Memory memory) {
        String subject = memory.getSubject();
        String content = memory.getContent();

        if (StringUtils.hasText(subject)) {
            return subject;
        }

        if (StringUtils.hasText(content) && content.length() > 10) {
            return content.substring(0, 10) + "...";
        }

        return content != null ? content : "未命名";
    }

    /**
     * 根据记忆类型获取节点颜色
     *
     * @param type 记忆类型
     * @return 颜色代码（十六进制）
     */
    private String getNodeColor(MemoryType type) {
        if (type == null) {
            return "#999999";
        }

        return switch (type) {
            case FACT -> "#3498db";    // 蓝色
            case EMOTION -> "#e74c3c"; // 红色
            case EVENT -> "#2ecc71";   // 绿色
        };
    }

    /**
     * 获取关系标签（用于显示）
     *
     * @param type 关系类型
     * @return 关系标签
     */
    private String getRelationLabel(RelationType type) {
        if (type == null) {
            return "关联";
        }

        return switch (type) {
            case CAUSE -> "导致";
            case TEMPORAL -> "时序";
            case ENTITY -> "实体关联";
        };
    }
}
