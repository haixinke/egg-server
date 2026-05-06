package com.aicompanion.application.service.llm;

import java.util.stream.Stream;

/**
 * LLM Provider接口
 *
 * 定义大语言模型提供商的统一接口
 * 支持多个提供商实现：智谱AI、OpenAI、Anthropic等
 *
 * @author AI Companion Team
 */
public interface LLMProvider {

    /**
     * 同步聊天
     *
     * @param request LLM请求
     * @return LLM响应
     */
    LLMResponse chat(LLMRequest request);

    /**
     * 流式聊天
     *
     * @param request LLM请求
     * @return 流式响应（每个chunk）
     */
    Stream<String> chatStream(LLMRequest request);

    /**
     * 获取提供商名称
     *
     * @return 提供商名称（如：zhipu、openai、anthropic）
     */
    String getProviderName();
}
