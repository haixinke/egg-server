package com.aicompanion.infrastructure.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 缓存配置（MVP阶段使用本地内存缓存，后续切换Redis）
 *
 * @author AI Companion Team
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * 本地内存缓存管理器（MVP阶段）
     * TODO: 后续切换为Redis缓存管理器
     */
    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager();
    }
}
