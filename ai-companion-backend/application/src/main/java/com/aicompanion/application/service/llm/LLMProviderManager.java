package com.aicompanion.application.service.llm;

import com.aicompanion.infrastructure.config.LlmProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * LLM提供商管理器
 * 负责根据场景选择合适的Provider，实现自动故障转移
 *
 * @author AI Companion Team
 * @since 2026-04-10
 */
@Slf4j
@Service
public class LLMProviderManager implements LLMProvider {

    private final LlmProperties llmProperties;
    private final LLMProviderFactory providerFactory;

    /**
     * Provider失败计数器（用于故障转移判断）
     * Key: Provider名称, Value: 失败次数
     */
    private final Map<String, AtomicInteger> failureCounters = new ConcurrentHashMap<>();

    /**
     * 失败阈值：连续失败达到此次数后切换到备用Provider
     */
    private static final int FAILURE_THRESHOLD = 3;

    /**
     * 失败计数器重置时间（毫秒）：30分钟后重置失败计数
     */
    private static final long FAILURE_RESET_TIME_MS = 30 * 60 * 1000;

    /**
     * 上次失败时间戳（用于判断是否重置计数器）
     * Key: Provider名称, Value: 上次失败时间戳
     */
    private final Map<String, Long> lastFailureTime = new ConcurrentHashMap<>();

    public LLMProviderManager(LlmProperties llmProperties, LLMProviderFactory providerFactory) {
        this.llmProperties = llmProperties;
        this.providerFactory = providerFactory;
    }

    /**
     * 获取场景对应的Provider（自动故障转移）
     *
     * @param scene 使用场景
     * @return 可用的LLMProvider实例
     * @throws IllegalStateException 如果所有Provider都不可用
     */
    public LLMProvider getProvider(LLMScene scene) {
        List<String> providers = getProvidersForScene(scene);

        if (providers.isEmpty()) {
            throw new IllegalStateException("场景 " + scene + " 没有配置任何Provider");
        }

        // 尝试按顺序使用Provider
        for (String providerName : providers) {
            LLMProvider provider = providerFactory.getProvider(providerName);

            if (provider != null && isProviderHealthy(providerName)) {
                log.debug("场景 {} 使用 Provider: {}", scene, providerName);
                return provider;
            }

            if (provider == null) {
                log.warn("Provider {} 未正确初始化，尝试下一个", providerName);
            }
        }

        throw new IllegalStateException("场景 " + scene + " 的所有Provider都不可用");
    }

    /**
     * 获取主Provider（用于默认场景）
     *
     * @return 主LLMProvider实例
     */
    public LLMProvider getPrimaryProvider() {
        String primary = llmProperties.getPrimary();
        LLMProvider provider = providerFactory.getProvider(primary);

        if (provider == null) {
            throw new IllegalStateException("主Provider " + primary + " 未正确初始化");
        }

        return provider;
    }

    /**
     * 获取场景对应的备用Provider（用于手动切换）
     *
     * @param scene 使用场景
     * @return 备用的LLMProvider实例
     * @throws IllegalStateException 如果没有备用Provider
     */
    public LLMProvider getBackupProvider(LLMScene scene) {
        List<String> providers = getProvidersForScene(scene);

        if (providers.size() < 2) {
            throw new IllegalStateException("场景 " + scene + " 没有配置备用Provider");
        }

        // 返回第二个Provider作为备用
        String backupProviderName = providers.get(1);
        LLMProvider backupProvider = providerFactory.getProvider(backupProviderName);

        if (backupProvider == null) {
            throw new IllegalStateException("备用Provider " + backupProviderName + " 未正确初始化");
        }

        log.info("使用备用Provider: {} (场景: {})", backupProviderName, scene);
        return backupProvider;
    }

    /**
     * 获取场景对应的Provider列表
     *
     * @param scene 使用场景
     * @return Provider名称列表（按优先级排序）
     */
    private List<String> getProvidersForScene(LLMScene scene) {
        List<String> providers = new ArrayList<>();

        // 主Provider放在第一位
        providers.add(llmProperties.getPrimary());

        // 添加fallback Provider
        for (String fallback : llmProperties.getFallback()) {
            if (!providers.contains(fallback)) {
                providers.add(fallback);
            }
        }

        return providers;
    }

    /**
     * 记录Provider调用失败
     *
     * @param providerName Provider名称
     */
    public void recordFailure(String providerName) {
        AtomicInteger counter = failureCounters.computeIfAbsent(
            providerName,
            k -> new AtomicInteger(0)
        );

        int failures = counter.incrementAndGet();
        long now = System.currentTimeMillis();
        lastFailureTime.put(providerName, now);

        log.warn("Provider {} 调用失败，当前失败次数: {}", providerName, failures);

        // 如果达到阈值，记录警告日志
        if (failures >= FAILURE_THRESHOLD) {
            log.error("Provider {} 连续失败 {} 次，建议检查服务状态或切换到备用Provider",
                     providerName, failures);
        }
    }

    /**
     * 记录Provider调用成功（重置失败计数）
     *
     * @param providerName Provider名称
     */
    public void recordSuccess(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);

        if (counter != null) {
            int previousFailures = counter.getAndSet(0);
            lastFailureTime.remove(providerName);

            if (previousFailures > 0) {
                log.info("Provider {} 调用成功，重置失败计数（之前失败次数: {}）",
                        providerName, previousFailures);
            }
        }
    }

    /**
     * 判断Provider是否健康（失败次数未超过阈值，或在重置时间内）
     *
     * @param providerName Provider名称
     * @return true表示健康，false表示不健康
     */
    private boolean isProviderHealthy(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);

        // 没有失败记录，认为健康
        if (counter == null || counter.get() == 0) {
            return true;
        }

        // 检查是否需要重置计数器（超过重置时间）
        Long lastFailure = lastFailureTime.get(providerName);
        if (lastFailure != null) {
            long timeSinceLastFailure = System.currentTimeMillis() - lastFailure;
            if (timeSinceLastFailure > FAILURE_RESET_TIME_MS) {
                // 重置计数器
                counter.set(0);
                lastFailureTime.remove(providerName);
                log.info("Provider {} 失败计数器已重置（超过 {} 分钟未失败）",
                        providerName, FAILURE_RESET_TIME_MS / 60000);
                return true;
            }
        }

        // 失败次数未超过阈值，认为健康
        return counter.get() < FAILURE_THRESHOLD;
    }

    /**
     * 获取Provider的失败次数（用于监控）
     *
     * @param providerName Provider名称
     * @return 失败次数
     */
    public int getFailureCount(String providerName) {
        AtomicInteger counter = failureCounters.get(providerName);
        return counter == null ? 0 : counter.get();
    }

    /**
     * 重置指定Provider的失败计数（用于手动干预）
     *
     * @param providerName Provider名称
     */
    public void resetFailureCount(String providerName) {
        failureCounters.remove(providerName);
        lastFailureTime.remove(providerName);
        log.info("手动重置 Provider {} 的失败计数", providerName);
    }

    /**
     * 获取所有Provider的健康状态（用于监控）
     *
     * @return 健康状态Map，Key为Provider名称，Value为是否健康
     */
    public Map<String, Boolean> getProviderHealthStatus() {
        Map<String, Boolean> healthStatus = new ConcurrentHashMap<>();

        // 检查主Provider
        healthStatus.put(llmProperties.getPrimary(), isProviderHealthy(llmProperties.getPrimary()));

        // 检查fallback Provider
        for (String fallback : llmProperties.getFallback()) {
            healthStatus.put(fallback, isProviderHealthy(fallback));
        }

        return healthStatus;
    }

    // ========== LLMProvider 接口实现 ==========

    @Override
    public LLMResponse chat(LLMRequest request) {
        LLMProvider provider = getPrimaryProvider();
        try {
            LLMResponse response = provider.chat(request);
            recordSuccess(llmProperties.getPrimary());
            return response;
        } catch (Exception e) {
            recordFailure(llmProperties.getPrimary());
            throw e;
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        LLMProvider provider = getPrimaryProvider();
        try {
            Stream<String> stream = provider.chatStream(request);
            recordSuccess(llmProperties.getPrimary());
            return stream;
        } catch (Exception e) {
            recordFailure(llmProperties.getPrimary());
            throw e;
        }
    }

    @Override
    public String getProviderName() {
        return "manager:" + llmProperties.getPrimary();
    }
}
