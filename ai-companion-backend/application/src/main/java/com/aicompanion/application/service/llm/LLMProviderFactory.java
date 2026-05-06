package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM提供商工厂
 * 负责根据配置创建和缓存Provider实例
 *
 * @author AI Companion Team
 * @since 2026-04-10
 */
@Slf4j
@Component
public class LLMProviderFactory {

    private final LlmProperties llmProperties;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    /**
     * Provider缓存（Key: providerName, Value: Provider实例）
     */
    private final Map<String, LLMProvider> providerCache = new ConcurrentHashMap<>();

    public LLMProviderFactory(LlmProperties llmProperties, WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.llmProperties = llmProperties;
        this.webClientBuilder = webClientBuilder;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取指定名称的Provider实例（缓存）
     *
     * @param providerName Provider名称
     * @return LLMProvider实例
     * @throws IllegalArgumentException 如果Provider名称无效
     */
    public LLMProvider getProvider(String providerName) {
        return providerCache.computeIfAbsent(providerName, this::createProvider);
    }

    /**
     * 根据Provider名称创建对应的Provider实例
     *
     * @param providerName Provider名称
     * @return 新创建的LLMProvider实例
     * @throws IllegalArgumentException 如果Provider名称无效
     */
    private LLMProvider createProvider(String providerName) {
        log.info("创建LLM Provider: {}", providerName);

        LlmProperties.ProviderConfig config = llmProperties.getProviderConfig(providerName)
                .orElseThrow(() -> new IllegalArgumentException("未找到Provider配置: " + providerName));

        // 根据供应商类型创建对应的Provider实例
        return switch (providerName.toLowerCase()) {
            case "zhipu" -> createZhipuProvider(config);
            case "doubao" -> createDoubaoProvider(config);
            case "qwen" -> createQwenProvider(config);
            default -> throw new IllegalArgumentException("不支持的Provider类型: " + providerName);
        };
    }

    /**
     * 创建智谱AI Provider
     */
    private LLMProvider createZhipuProvider(LlmProperties.ProviderConfig config) {
        log.info("初始化智谱AI Provider - API Key: {}, Model: {}",
                maskApiKey(config.getApiKey()), config.getDefaultModel());

        return new ZhipuLLMProvider(
                config,
                config.getDefaultModel()
        );
    }

    /**
     * 创建豆包Provider
     */
    private LLMProvider createDoubaoProvider(LlmProperties.ProviderConfig config) {
        log.info("初始化豆包Provider - API Key: {}, Model: {}",
                maskApiKey(config.getApiKey()), config.getDefaultModel());

        return new DoubaoLLMProvider(
                config,
                config.getDefaultModel(),
                webClientBuilder
        );
    }

    /**
     * 创建通义千问Provider
     */
    private LLMProvider createQwenProvider(LlmProperties.ProviderConfig config) {
        log.info("初始化通义千问Provider - API Key: {}, Model: {}",
                maskApiKey(config.getApiKey()), config.getDefaultModel());

        return new QwenLLMProvider(
                config,
                config.getDefaultModel(),
                webClientBuilder,
                objectMapper
        );
    }

    /**
     * 清除Provider缓存
     */
    public void clearCache() {
        providerCache.clear();
        log.info("LLM Provider缓存已清除");
    }

    /**
     * 掩盖API密钥（用于日志输出）
     */
    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) {
            return "***";
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}
