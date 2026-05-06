package com.aicompanion.application.service.embedding;

import com.aicompanion.infrastructure.config.EmbeddingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Embedding Provider管理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmbeddingProviderManager {

    private final EmbeddingProperties properties;
    private final WebClient.Builder webClientBuilder;

    private final ConcurrentHashMap<String, AtomicInteger> failureCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, EmbeddingProvider> providerCache = new ConcurrentHashMap<>();

    public EmbeddingProvider getPrimaryProvider() {
        String primaryProvider = properties.getPrimary();
        return getProvider(primaryProvider)
                .orElseThrow(() -> new IllegalStateException("Embedding主供应商不可用: " + primaryProvider));
    }

    public Optional<EmbeddingProvider> getProvider(String providerName) {
        Optional<EmbeddingProvider> provider = createProviderWithRetry(providerName);
        if (provider.isPresent()) {
            resetFailureCounter(providerName);
            return provider;
        }

        log.warn("Embedding主供应商 {} 不可用，尝试备用供应商", providerName);
        for (String fallbackName : properties.getFallback()) {
            Optional<EmbeddingProvider> fallbackProvider = createProviderWithRetry(fallbackName);
            if (fallbackProvider.isPresent()) {
                log.info("切换到Embedding备用供应商: {}", fallbackName);
                resetFailureCounter(fallbackName);
                return fallbackProvider;
            }
        }

        log.error("所有Embedding供应商都不可用");
        return Optional.empty();
    }

    private Optional<EmbeddingProvider> createProviderWithRetry(String providerName) {
        int maxRetries = properties.getFailureHandling().getMaxRetries();

        for (int i = 0; i < maxRetries; i++) {
            try {
                EmbeddingProvider provider = providerCache.computeIfAbsent(providerName, name -> {
                    EmbeddingProperties.EmbeddingProviderConfig config =
                            properties.getProviderConfig(name)
                                    .orElseThrow(() -> new IllegalArgumentException("Embedding供应商配置不存在: " + name));

                    log.info("创建Embedding Provider: {} (模型: {})", name, config.getModel());

                    return switch (name.toLowerCase()) {
                        case "zhipu" -> new ZhipuEmbeddingProvider(config, webClientBuilder);
                        case "doubao" -> new DoubaoEmbeddingProvider(config, webClientBuilder);
                        default -> throw new IllegalArgumentException("不支持的Embedding供应商: " + name);
                    };
                });

                return Optional.of(provider);
            } catch (Exception e) {
                incrementFailureCounter(providerName);

                if (properties.getFailureHandling().getLogFailures()) {
                    log.warn("创建Embedding Provider失败 (尝试 {}/{}): {} - {}",
                            i + 1, maxRetries, providerName, e.getMessage());
                }

                if (i < maxRetries - 1) {
                    try {
                        Thread.sleep(properties.getFailureHandling().getRetryDelay().toMillis());
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return Optional.empty();
                    }
                }
            }
        }

        return Optional.empty();
    }

    private void incrementFailureCounter(String providerName) {
        failureCounters.computeIfAbsent(providerName, k -> new AtomicInteger(0))
                      .incrementAndGet();
    }

    private void resetFailureCounter(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        if (counter != null) {
            counter.set(0);
        }
    }

    public int getFailureCount(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        return counter != null ? counter.get() : 0;
    }

    public void clearFailureCounters() {
        failureCounters.clear();
        log.info("已清除所有Embedding供应商的失败计数");
    }

    public void clearCache() {
        providerCache.clear();
        log.info("已清除Embedding Provider缓存");
    }
}
