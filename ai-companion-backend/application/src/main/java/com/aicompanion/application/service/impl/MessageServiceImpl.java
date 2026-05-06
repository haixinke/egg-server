package com.aicompanion.application.service.impl;

import com.aicompanion.application.service.MessageService;
import com.aicompanion.application.service.memory.MemoryService;
import com.aicompanion.application.service.llm.LLMProvider;
import com.aicompanion.application.service.llm.LLMProviderManager;
import com.aicompanion.application.service.llm.LLMRequest;
import com.aicompanion.application.service.llm.LLMResponse;
import com.aicompanion.application.service.llm.LLMMessage;
import com.aicompanion.application.service.prompt.SystemPromptBuilder;
import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.application.service.emotion.EmotionAnalysisCacheService;
import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.application.service.embedding.EmbeddingException;
import com.aicompanion.application.service.knowledge.KnowledgeRetrievalService;
import com.aicompanion.domain.dto.request.SendMessageRequest;
import com.aicompanion.application.config.MemoryProperties;
import com.aicompanion.domain.dto.response.ChatPromptResponse;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.dto.response.MessageResponse;
import com.aicompanion.domain.dto.response.SendMessageResponse;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Conversation;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.domain.entity.Message;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.domain.event.DialogueCompletedEvent;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.ConversationMapper;
import com.aicompanion.infrastructure.repository.mapper.MessageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * 消息服务实现类
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final ConversationMapper conversationMapper;
    private final AiPetMapper aiPetMapper;
    private final LLMProviderManager llmProviderManager;
    private final SystemPromptBuilder systemPromptBuilder;
    private final MemoryService memoryService;
    private final MemoryProperties memoryProperties;
    private final ApplicationEventPublisher eventPublisher;
    /** 重型记忆提取线程池（调用LLM提取记忆） */
    private final Executor memoryTaskExecutor;
    /** 关键词情绪分析器（同步轻量，用于无缓存时的快速降级） */
    private final EmotionAnalyzer keywordEmotionAnalyzer;
    /** 情绪缓存服务（读取conversation表缓存的异步分析结果） */
    private final EmotionAnalysisCacheService emotionCacheService;
    /** Embedding服务（用于生成向量，复用避免重复计算） */
    private final EmbeddingService embeddingService;
    /** 知识检索服务 */
    private final KnowledgeRetrievalService knowledgeRetrievalService;
    private final TransactionTemplate transactionTemplate;

    @Value("${debug.store-chat-prompt:false}")
    private boolean storeChatPrompt;

    public MessageServiceImpl(
            MessageMapper messageMapper,
            ConversationMapper conversationMapper,
            AiPetMapper aiPetMapper,
            LLMProviderManager llmProviderManager,
            SystemPromptBuilder systemPromptBuilder,
            MemoryService memoryService,
            MemoryProperties memoryProperties,
            ApplicationEventPublisher eventPublisher,
            EmotionAnalyzer keywordEmotionAnalyzer,
            EmotionAnalysisCacheService emotionCacheService,
            EmbeddingService embeddingService,
            KnowledgeRetrievalService knowledgeRetrievalService,
            Executor memoryTaskExecutor,
            TransactionTemplate transactionTemplate) {
        this.messageMapper = messageMapper;
        this.conversationMapper = conversationMapper;
        this.aiPetMapper = aiPetMapper;
        this.llmProviderManager = llmProviderManager;
        this.systemPromptBuilder = systemPromptBuilder;
        this.memoryService = memoryService;
        this.memoryProperties = memoryProperties;
        this.eventPublisher = eventPublisher;
        this.memoryTaskExecutor = memoryTaskExecutor;
        this.keywordEmotionAnalyzer = keywordEmotionAnalyzer;
        this.emotionCacheService = emotionCacheService;
        this.embeddingService = embeddingService;
        this.knowledgeRetrievalService = knowledgeRetrievalService;
        this.transactionTemplate = transactionTemplate;
    }

    private static final int DEFAULT_HISTORY_LIMIT = 50;
    private static final int MAX_HISTORY_LIMIT = 100;
    private static final int CONVERSATION_HISTORY_LIMIT = 5;
    private static final int EMOTION_HISTORY_LIMIT = 5;
    private static final int KNOWLEDGE_TOP_K = 2;

    /**
     * Token预算裁剪结果
     */
    private record TrimmedContext(List<String> context, List<Message> history) {}

    @Override
    public SendMessageResponse sendMessage(Long userId, SendMessageRequest request) {
        long totalStart = System.currentTimeMillis();
        long stepStart;

        // 1. 参数校验 + 幂等检查
        stepStart = System.currentTimeMillis();
        validateSendMessageRequest(request);
        Message existingMessage = messageMapper.selectByMessageId(request.getMessageId());
        if (existingMessage != null) {
            log.info("消息已存在，返回已有消息: messageId={}", request.getMessageId());
            return buildIdempotentResponse(existingMessage);
        }
        log.info("[PERF] step1_校验幂等: {}ms", System.currentTimeMillis() - stepStart);

        // 2. 查询对话和AI宠物 + 对话历史
        stepStart = System.currentTimeMillis();
        Conversation conversation = conversationMapper.selectById(request.getConversationId());
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "对话不存在: conversationId=" + request.getConversationId());
        }
        if (!conversation.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.CONVERSATION_ACCESS_DENIED, "无权访问该对话");
        }
        AiPet aiPet = aiPetMapper.selectById(conversation.getAiPetId());
        if (aiPet == null) {
            throw new BizException(ErrorCode.AI_PET_NOT_FOUND, "AI宠物不存在: aiPetId=" + conversation.getAiPetId());
        }
        List<Message> conversationHistory = messageMapper.selectByConversationIdLimit(
                conversation.getId(), CONVERSATION_HISTORY_LIMIT);
        List<Message> recentHistory = conversationHistory.size() > EMOTION_HISTORY_LIMIT
                ? conversationHistory.subList(0, EMOTION_HISTORY_LIMIT)
                : conversationHistory;
        log.info("[PERF] step2_DB查询(对话+宠物+历史): {}ms", System.currentTimeMillis() - stepStart);

        // 3. 读取缓存情绪（无缓存则keyword降级）— 同步轻量，<1ms
        stepStart = System.currentTimeMillis();
        EmotionAnalysis emotionAnalysis = emotionCacheService.getCachedEmotion(conversation);
        if (emotionAnalysis == null) {
            emotionAnalysis = keywordEmotionAnalyzer.analyze(request.getContent(), recentHistory);
            log.debug("无缓存情绪，使用keyword分析: type={}", emotionAnalysis.getEmotionType());
        } else {
            log.debug("使用缓存情绪: type={}, confidence={}", emotionAnalysis.getEmotionType(), emotionAnalysis.getConfidence());
        }
        log.info("[PERF] step3_情绪(缓存/keyword): {}ms", System.currentTimeMillis() - stepStart);

        // 4. Embedding一次 + 并行记忆检索和知识检索
        stepStart = System.currentTimeMillis();
        String embeddingStr = null;
        try {
            long embedStart = System.currentTimeMillis();
            float[] embedding = embeddingService.embed(request.getContent());
            embeddingStr = floatArrayToString(embedding);
            log.info("[PERF]   step4a_Embedding: {}ms", System.currentTimeMillis() - embedStart);
        } catch (EmbeddingException e) {
            log.warn("Embedding生成失败，将降级到文本检索: {}", e.getMessage());
        }

        // 并行执行记忆检索和知识检索
        final String finalEmbeddingStr = embeddingStr;
        final String userContent = request.getContent();
        final int topK = 3; // 记忆检索topK

        CompletableFuture<List<String>> memoryFuture = CompletableFuture.supplyAsync(() -> {
            try {
                if (finalEmbeddingStr != null) {
                    // 使用预计算向量检索（跳过重复embedding）
                    List<com.aicompanion.domain.entity.Memory> memories =
                            memoryService.searchRelevantMemoriesWithEmbedding(aiPet.getId(), finalEmbeddingStr, topK);
                    return memories.stream()
                            .map(m -> {
                                MemoryType type = MemoryType.fromCode(m.getMemoryType());
                                String typeDesc = type != null ? type.getDescription() : m.getMemoryType();
                                return String.format("[%s] %s: %s", typeDesc, m.getSubject(), m.getContent());
                            })
                            .toList();
                } else {
                    // 降级：使用文本检索
                    List<com.aicompanion.domain.entity.Memory> memories =
                            memoryService.searchRelevantMemories(aiPet.getId(), userContent, topK);
                    return memories.stream()
                            .map(m -> {
                                MemoryType type = MemoryType.fromCode(m.getMemoryType());
                                String typeDesc = type != null ? type.getDescription() : m.getMemoryType();
                                return String.format("[%s] %s: %s", typeDesc, m.getSubject(), m.getContent());
                            })
                            .toList();
                }
            } catch (Exception e) {
                log.warn("记忆检索失败，继续对话: {}", e.getMessage());
                return Collections.<String>emptyList();
            }
        });

        CompletableFuture<List<Knowledge>> knowledgeFuture = CompletableFuture.supplyAsync(() -> {
            try {
                if (finalEmbeddingStr != null) {
                    return knowledgeRetrievalService.searchByPrecomputedVector(finalEmbeddingStr, KNOWLEDGE_TOP_K);
                } else {
                    // 降级：使用文本检索
                    return knowledgeRetrievalService.searchByVector(userContent, KNOWLEDGE_TOP_K);
                }
            } catch (Exception e) {
                log.warn("知识检索失败，继续对话: {}", e.getMessage());
                return Collections.<Knowledge>emptyList();
            }
        });

        CompletableFuture.allOf(memoryFuture, knowledgeFuture).join();

        List<String> memoryContext;
        List<Knowledge> knowledgeList;
        try {
            memoryContext = memoryFuture.get();
            knowledgeList = knowledgeFuture.get();
        } catch (Exception e) {
            log.error("并行检索异常: {}", e.getMessage(), e);
            memoryContext = Collections.emptyList();
            knowledgeList = Collections.emptyList();
        }
        log.info("[PERF] step4_Embedding+并行检索(记忆+知识): {}ms", System.currentTimeMillis() - stepStart);

        // DEBUG: 打印检索结果
        if (log.isDebugEnabled()) {
            log.debug("[DEBUG] ===== 记忆检索结果({}条) =====", memoryContext.size());
            for (int i = 0; i < memoryContext.size(); i++) {
                log.debug("[DEBUG] [记忆{}] {}", i, memoryContext.get(i));
            }
            log.debug("[DEBUG] ===== 记忆检索结束 =====");
            log.debug("[DEBUG] ===== 知识检索结果({}条) =====", knowledgeList.size());
            for (int i = 0; i < knowledgeList.size(); i++) {
                Knowledge k = knowledgeList.get(i);
                log.debug("[DEBUG] [知识{}] category={}, title={}, content={}", i, k.getCategory(), k.getTitle(), k.getContent());
            }
            log.debug("[DEBUG] ===== 知识检索结束 =====");
        }

        // 5. 构建用户消息
        Message userMessage = buildUserMessage(request, emotionAnalysis);

        // 6. 获取AI回复（使用已检索的知识，不再重复检索）
        stepStart = System.currentTimeMillis();
        String aiResponse;
        String[] promptHolder = new String[1];
        try {
            aiResponse = getAIResponse(aiPet, request.getContent(), emotionAnalysis,
                    memoryContext, knowledgeList, conversationHistory, promptHolder);
        } catch (Exception e) {
            log.error("LLM调用失败: conversationId={}, error={}",
                    conversation.getId(), e.getMessage(), e);
            aiResponse = getDefaultResponse();
        }
        log.info("[PERF] step5_AI回复(提示词+LLM): {}ms", System.currentTimeMillis() - stepStart);

        // 7. 构建AI消息 + 事件（包含recentHistory供异步情绪更新使用）
        String chatPrompt = storeChatPrompt ? promptHolder[0] : null;
        Message aiMessage = buildAIMessage(conversation.getId(), aiResponse, chatPrompt);
        DialogueCompletedEvent event = DialogueCompletedEvent.builder()
                .aiPetId(aiPet.getId())
                .userId(conversation.getUserId())
                .userMessage(request.getContent())
                .aiResponse(aiResponse)
                .emotionAnalysis(emotionAnalysis)
                .conversationId(conversation.getId())
                .recentHistory(recentHistory)
                .timestamp(LocalDateTime.now())
                .build();

        // 8. 保存消息（短事务）
        stepStart = System.currentTimeMillis();
        transactionTemplate.executeWithoutResult(status -> {
            messageMapper.insert(userMessage);
            messageMapper.insert(aiMessage);
            eventPublisher.publishEvent(event);
        });
        log.info("[PERF] step6_DB写入(消息保存): {}ms", System.currentTimeMillis() - stepStart);
        log.info("保存消息成功: userMessageId={}, aiMessageId={}, conversationId={}",
                userMessage.getId(), aiMessage.getId(), userMessage.getConversationId());

        // 9. 异步提取记忆（不阻塞主流程）
        extractMemoriesAsync(aiPet.getId(), conversation.getId(), request.getContent(), aiResponse);

        log.info("[PERF] ========== 总耗时: {}ms ==========", System.currentTimeMillis() - totalStart);
        return SendMessageResponse.builder()
                .userMessageId(userMessage.getId())
                .aiMessageId(aiMessage.getId())
                .aiContent(aiResponse)
                .createdAt(aiMessage.getCreatedAt())
                .build();
    }

    @Override
    public List<MessageResponse> getMessageHistory(Long conversationId, Integer limit) {
        int actualLimit = (limit != null && limit > 0) ? Math.min(limit, MAX_HISTORY_LIMIT) : DEFAULT_HISTORY_LIMIT;
        List<Message> messages = messageMapper.selectByConversationIdLimit(conversationId, actualLimit);
        return messages.stream()
                .map(MessageResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<MessageResponse> getMessageHistory(Long conversationId) {
        return getMessageHistory(conversationId, DEFAULT_HISTORY_LIMIT);
    }

    @Override
    public EmotionAnalysis analyzeEmotion(String content) {
        return keywordEmotionAnalyzer.analyze(content, List.of());
    }

    @Override
    public boolean checkMessageIdempotence(Long conversationId, String messageId) {
        Message existingMessage = messageMapper.selectByMessageId(messageId);
        return existingMessage != null;
    }

    @Override
    public ChatPromptResponse getChatPrompt(Long userId, Long conversationId, Long messageId) {
        // 1. 查询消息
        Message message = messageMapper.selectById(messageId);
        if (message == null) {
            throw new BizException(ErrorCode.MESSAGE_NOT_FOUND, "消息不存在");
        }

        // 2. 校验消息是否属于该对话
        if (!message.getConversationId().equals(conversationId)) {
            throw new BizException(ErrorCode.MESSAGE_NOT_FOUND, "消息不存在于该对话中");
        }

        // 3. 校验用户对该对话的访问权限
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "对话不存在");
        }
        if (!conversation.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.CONVERSATION_ACCESS_DENIED, "无权访问此对话");
        }

        // 4. 校验消息是否为AI消息
        if (message.getRole() != Message.ROLE_AI) {
            throw new BizException(ErrorCode.BAD_REQUEST, "该消息不是AI消息，无提示词");
        }

        // 5. 返回提示词响应
        return ChatPromptResponse.from(message);
    }

    /**
     * 获取AI回复
     *
     * 使用已检索的记忆和知识构建提示词，不再重复调用知识检索。
     *
     * @param aiPet AI宠物
     * @param userMessage 用户消息
     * @param emotionAnalysis 已完成的情绪分析结果
     * @param memoryContext 已检索的记忆上下文
     * @param knowledgeList 已检索的知识列表
     * @param conversationHistory 对话历史
     * @param promptHolder 输出参数，用于传出完整提示词（system + user）
     * @return AI回复
     */
    private String getAIResponse(AiPet aiPet, String userMessage, EmotionAnalysis emotionAnalysis,
                                  List<String> memoryContext, List<Knowledge> knowledgeList,
                                  List<Message> conversationHistory, String[] promptHolder) {
        long stepStart;

        // 1. 合并记忆上下文和知识上下文
        stepStart = System.currentTimeMillis();
        List<String> combinedContext = new ArrayList<>(memoryContext);

        // 使用已检索的知识列表格式化（不再调用searchByVector）
        String knowledgeStr = systemPromptBuilder.buildKnowledgeContext(knowledgeList);
        if (!knowledgeStr.isBlank()) {
            combinedContext.add(knowledgeStr);
        }
        log.info("[PERF]   step5a_上下文合并: {}ms", System.currentTimeMillis() - stepStart);

        // 2. Token预算保护
        TrimmedContext trimmed = trimContextToFitBudget(combinedContext, conversationHistory);

        // 3. 构建带情绪适配的系统提示词（使用裁剪后的上下文）
        String systemPrompt = systemPromptBuilder.buildWithEmotionAdaptation(
                aiPet, trimmed.history(), trimmed.context(), emotionAnalysis);

        log.debug("[DEBUG] ===== 构建的系统提示词 =====\n{}\n[DEBUG] ===== 系统提示词结束 =====", systemPrompt);

        // 4. 构建消息列表
        List<LLMMessage> messages = Arrays.asList(
                LLMMessage.system(systemPrompt),
                LLMMessage.user(userMessage)
        );

        // 输出完整提示词供调用方使用
        if (promptHolder != null) {
            promptHolder[0] = "【系统提示词】\n" + systemPrompt + "\n\n【用户消息】\n" + userMessage;
        }

        // 5. 调用LLM
        stepStart = System.currentTimeMillis();
        LLMRequest llmRequest = LLMRequest.builder()
                .messages(messages)
                .temperature(0.7)
                .maxTokens(400)
                .build();

        LLMProvider llmProvider = llmProviderManager.getProvider(com.aicompanion.application.service.llm.LLMScene.CHAT);
        LLMResponse llmResponse = llmProvider.chat(llmRequest);
        log.info("[PERF]   step5b_LLM调用: {}ms", System.currentTimeMillis() - stepStart);

        return llmResponse.getContent();
    }

    /**
     * 构建用户消息
     */
    private Message buildUserMessage(SendMessageRequest request, EmotionAnalysis emotionAnalysis) {
        return Message.builder()
                .conversationId(request.getConversationId())
                .role(Message.ROLE_USER)
                .content(request.getContent())
                .emotionScore(BigDecimal.valueOf(emotionAnalysis.getEmotionScore()))
                .emotionType(emotionAnalysis.getEmotionType())
                .messageId(request.getMessageId())
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * 构建AI消息
     */
    private Message buildAIMessage(Long conversationId, String content, String chatPrompt) {
        return Message.builder()
                .conversationId(conversationId)
                .role(Message.ROLE_AI)
                .content(content)
                .chatPrompt(chatPrompt)
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * 构建幂等性响应（返回已有消息）
     */
    private SendMessageResponse buildIdempotentResponse(Message existingMessage) {
        Long aiMessageId = null;
        String aiContent = null;

        List<Message> afterMessages = messageMapper.selectByConversationIdAfterTime(
                existingMessage.getConversationId(),
                existingMessage.getCreatedAt(),
                1);
        if (!afterMessages.isEmpty()) {
            Message aiMessage = afterMessages.get(0);
            aiMessageId = aiMessage.getId();
            aiContent = aiMessage.getContent();
        }

        return SendMessageResponse.builder()
                .userMessageId(existingMessage.getId())
                .aiMessageId(aiMessageId)
                .aiContent(aiContent)
                .createdAt(existingMessage.getCreatedAt())
                .build();
    }

    /**
     * 获取默认回复（LLM调用失败时使用）
     */
    private String getDefaultResponse() {
        return "抱歉，我现在有点累，稍后再聊好吗？";
    }

    /**
     * 校验发送消息请求
     */
    private void validateSendMessageRequest(SendMessageRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请求参数不能为空");
        }
        if (request.getConversationId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "对话ID不能为空");
        }
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new BizException(ErrorCode.MESSAGE_EMPTY, "消息内容不能为空");
        }
        if (request.getContent().length() > 5000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "消息内容长度不能超过5000");
        }
        if (request.getMessageId() == null || request.getMessageId().trim().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "消息ID不能为空");
        }
    }

    /**
     * Token预算保护：裁剪上下文列表和对话历史确保总量不超出预算
     *
     * @param context  记忆和知识上下文列表
     * @param history  对话历史（DESC排序，最早的在末尾）
     * @return 裁剪后的上下文和历史
     */
    private TrimmedContext trimContextToFitBudget(List<String> context, List<Message> history) {
        int maxTokens = systemPromptBuilder.getMaxTokens();
        int contextBudget = maxTokens - 500;

        List<String> trimmed = new ArrayList<>(context);
        int contextTokens = trimmed.stream()
                .mapToInt(systemPromptBuilder::estimateTokens)
                .sum();
        List<Message> trimmedHistory = new ArrayList<>(history);
        int historyTokens = trimmedHistory.stream()
                .mapToInt(msg -> systemPromptBuilder.estimateTokens(msg.getContent()))
                .sum();

        int totalTokens = contextTokens + historyTokens;

        if (totalTokens <= contextBudget) {
            return new TrimmedContext(trimmed, trimmedHistory);
        }

        log.warn("上下文Token({})超出预算({})，开始裁剪", totalTokens, contextBudget);

        while (!trimmed.isEmpty() && (contextTokens + historyTokens) > contextBudget) {
            String removed = trimmed.remove(trimmed.size() - 1);
            contextTokens -= systemPromptBuilder.estimateTokens(removed);
            log.debug("裁剪上下文条目，剩余{}条", trimmed.size());
        }

        while (!trimmedHistory.isEmpty() && (contextTokens + historyTokens) > contextBudget) {
            Message removed = trimmedHistory.remove(trimmedHistory.size() - 1);
            historyTokens -= systemPromptBuilder.estimateTokens(removed.getContent());
            log.debug("裁剪对话历史，剩余{}条", trimmedHistory.size());
        }

        return new TrimmedContext(trimmed, trimmedHistory);
    }

    /**
     * float数组转pgvector格式的字符串
     */
    private String floatArrayToString(float[] array) {
        if (array == null || array.length == 0) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * 异步提取记忆
     *
     * @param aiPetId AI宠物ID
     * @param conversationId 对话ID
     * @param userMessage 用户消息
     * @param aiResponse AI回复
     */
    private void extractMemoriesAsync(Long aiPetId, Long conversationId, String userMessage, String aiResponse) {
        if (!memoryProperties.getAutoExtract().isEnabled()) {
            log.debug("记忆自动提取已禁用，跳过");
            return;
        }

        if (!memoryService.isAvailable()) {
            log.warn("记忆服务不可用，跳过记忆提取");
            return;
        }

        if (memoryProperties.getAutoExtract().isAsync() && memoryTaskExecutor != null) {
            memoryTaskExecutor.execute(() -> {
                try {
                    log.debug("开始异步提取记忆: aiPetId={}, conversationId={}", aiPetId, conversationId);
                    memoryService.extractAndSaveMemories(aiPetId, conversationId, userMessage, aiResponse);
                    log.debug("异步提取记忆完成: aiPetId={}, conversationId={}", aiPetId, conversationId);
                } catch (Exception e) {
                    log.error("异步提取记忆失败: aiPetId={}, conversationId={}, error={}", aiPetId, conversationId, e.getMessage(), e);
                }
            });
        } else {
            extractMemoriesSync(aiPetId, conversationId, userMessage, aiResponse);
        }
    }

    /**
     * 同步提取记忆
     */
    private void extractMemoriesSync(Long aiPetId, Long conversationId, String userMessage, String aiResponse) {
        try {
            log.debug("开始同步提取记忆: aiPetId={}, conversationId={}", aiPetId, conversationId);
            memoryService.extractAndSaveMemories(aiPetId, conversationId, userMessage, aiResponse);
            log.debug("同步提取记忆完成: aiPetId={}, conversationId={}", aiPetId, conversationId);
        } catch (Exception e) {
            log.error("同步提取记忆失败: aiPetId={}, conversationId={}, error={}", aiPetId, conversationId, e.getMessage(), e);
        }
    }
}
