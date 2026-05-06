package com.aicompanion.application.service.prompt;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.domain.entity.Message;

import java.util.List;

/**
 * 系统提示词构建器接口
 *
 * 负责构建发送给LLM的系统提示词
 *
 * @author AI Companion Team
 */
public interface SystemPromptBuilder {

    /**
     * 构建完整的系统提示词
     *
     * 提示词结构：
     * 1. 系统提示词（固定）：角色定位和对话原则
     * 2. AI性格特质（动态）：五行属性 + 性格参数 + 成长状态
     * 3. 记忆上下文（动态）：从对话中提取的相关记忆
     * 4. 对话历史（动态）：最近N条消息
     * 5. 知识上下文（动态）：知识库相关知识
     *
     * @param aiPet AI宠物实体
     * @param conversationHistory 对话历史（最近的消息，按时间倒序）
     * @param knowledgeContext 知识库上下文（包括记忆上下文和知识库上下文）
     * @return 完整的系统提示词
     */
    String build(AiPet aiPet, List<Message> conversationHistory, List<String> knowledgeContext);

    /**
     * 构建完整的系统提示词（包含记忆上下文）
     *
     * 这是build方法的便捷重载，专门用于包含记忆上下文的场景
     *
     * @param aiPet AI宠物实体
     * @param conversationHistory 对话历史
     * @param memoryContext 记忆上下文（从记忆系统检索到的相关记忆）
     * @param knowledgeContext 知识库上下文（从知识库检索到的相关知识）
     * @return 完整的系统提示词
     */
    default String buildWithMemory(
            AiPet aiPet,
            List<Message> conversationHistory,
            List<String> memoryContext,
            List<String> knowledgeContext) {
        // 合并记忆上下文和知识库上下文
        List<String> combinedContext = new java.util.ArrayList<>();
        if (memoryContext != null && !memoryContext.isEmpty()) {
            combinedContext.addAll(memoryContext);
        }
        if (knowledgeContext != null && !knowledgeContext.isEmpty()) {
            combinedContext.addAll(knowledgeContext);
        }
        return build(aiPet, conversationHistory, combinedContext);
    }

    /**
     * 构建基础系统提示词（角色定位）
     *
     * @param aiPet AI宠物实体
     * @return 基础系统提示词
     */
    String buildBasePrompt(AiPet aiPet);

    /**
     * 构建AI性格特质描述
     *
     * @param aiPet AI宠物实体
     * @return 性格特质描述
     */
    String buildPersonalityDescription(AiPet aiPet);

    /**
     * 构建对话历史格式化文本
     *
     * @param history 对话历史
     * @return 格式化的对话历史
     */
    String buildConversationHistory(List<Message> history);

    /**
     * 估算Token数量
     *
     * @param text 文本
     * @return 估算的Token数
     */
    int estimateTokens(String text);

    /**
     * 获取最大Token限制
     *
     * @return 最大Token数
     */
    int getMaxTokens();

    /**
     * 构建知识上下文
     *
     * <p>根据用户消息检索相关知识，并格式化为上下文字符串
     *
     * @param userMessage 用户消息
     * @param topK 检索的知识数量（默认3）
     * @return 格式化的知识上下文，检索失败时返回空字符串
     */
    default String buildKnowledgeContext(String userMessage, int topK) {
        return "";
    }

    /**
     * 构建知识上下文（使用默认topK=3）
     *
     * @param userMessage 用户消息
     * @return 格式化的知识上下文
     */
    default String buildKnowledgeContext(String userMessage) {
        return buildKnowledgeContext(userMessage, 3);
    }

    /**
     * 使用已检索的Knowledge列表构建知识上下文（跳过向量检索）
     *
     * @param knowledgeList 已检索的知识列表
     * @return 格式化的知识上下文，列表为空时返回空字符串
     */
    default String buildKnowledgeContext(List<Knowledge> knowledgeList) {
        return "";
    }

    /**
     * 构建带情绪适配的系统提示词（推荐使用，避免重复分析）
     *
     * <p>根据已有的情绪分析结果，动态调整AI性格参数后构建提示词。
     *
     * @param aiPet AI宠物实体
     * @param conversationHistory 对话历史
     * @param knowledgeContext 上下文（包含记忆和知识）
     * @param emotionAnalysis 已完成的情绪分析结果
     * @return 带情绪适配的完整系统提示词
     */
    default String buildWithEmotionAdaptation(
            AiPet aiPet,
            List<Message> conversationHistory,
            List<String> knowledgeContext,
            EmotionAnalysis emotionAnalysis) {
        return build(aiPet, conversationHistory, knowledgeContext);
    }

    /**
     * 构建带情绪适配的系统提示词（旧版，仅根据用户消息分析）
     *
     * @param aiPet AI宠物实体
     * @param conversationHistory 对话历史
     * @param knowledgeContext 上下文（包含记忆和知识）
     * @param userMessage 用户消息（用于情绪分析）
     * @return 带情绪适配的完整系统提示词
     * @deprecated 使用 {@link #buildWithEmotionAdaptation(AiPet, List, List, EmotionAnalysis)} 代替
     */
    @Deprecated
    default String buildWithEmotionAdaptation(
            AiPet aiPet,
            List<Message> conversationHistory,
            List<String> knowledgeContext,
            String userMessage) {
        return build(aiPet, conversationHistory, knowledgeContext);
    }
}
