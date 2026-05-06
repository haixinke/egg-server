package com.aicompanion.application.service.emotion;

import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Message;

import java.util.List;

/**
 * 情绪分析策略接口
 *
 * 支持多种实现方式：关键词匹配、LLM分析、混合模式
 *
 * @author AI Companion Team
 */
public interface EmotionAnalyzer {

    /**
     * 分析用户情绪
     *
     * @param userMessage   用户当前消息
     * @param recentHistory 最近对话历史（可为空，用于上下文分析）
     * @return 情绪分析结果
     */
    EmotionAnalysis analyze(String userMessage, List<Message> recentHistory);

    /**
     * 获取分析器类型标识
     *
     * @return 类型标识（keyword / llm / hybrid）
     */
    String getType();
}
