package com.aicompanion.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Embedding配置属性（从YML绑定）
 */
@Data
@Validated
@ConfigurationProperties(prefix = "embedding")
public class EmbeddingProperties {

    @NotBlank(message = "Embedding主供应商不能为空")
    private String primary;

    private List<String> fallback = new ArrayList<>();

    @Valid
    private TimeoutConfig timeout = new TimeoutConfig();

    @Valid
    private FailureHandlingConfig failureHandling = new FailureHandlingConfig();

    @NotNull(message = "Embedding供应商配置不能为空")
    @Size(min = 1, message = "至少配置一个Embedding供应商")
    private Map<String, EmbeddingProviderConfig> providers = new HashMap<>();

    public Optional<EmbeddingProviderConfig> getProviderConfig(String providerName) {
        return Optional.ofNullable(providers.get(providerName));
    }

    public Optional<EmbeddingProviderConfig> getPrimaryProviderConfig() {
        return getProviderConfig(primary);
    }

    public void validate() {
        if (!providers.containsKey(primary)) {
            throw new IllegalStateException("Embedding主供应商配置不存在: " + primary);
        }

        for (String fallbackName : fallback) {
            if (!providers.containsKey(fallbackName)) {
                throw new IllegalStateException("Embedding备用供应商配置不存在: " + fallbackName);
            }
        }
    }

    @Data
    public static class TimeoutConfig {
        @DurationUnit(ChronoUnit.MILLIS)
        private Duration connect = Duration.ofMillis(5000);

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration read = Duration.ofMillis(30000);
    }

    @Data
    public static class FailureHandlingConfig {
        @Min(0)
        @Max(10)
        private Integer maxRetries = 2;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration retryDelay = Duration.ofMillis(1000);

        private Boolean logFailures = true;
    }

    @Data
    public static class EmbeddingProviderConfig {
        @NotBlank(message = "Embedding API密钥不能为空")
        private String apiKey;

        @NotBlank(message = "Embedding API地址不能为空")
        private String apiUrl;

        @NotBlank(message = "Embedding模型不能为空")
        private String model;

        @Min(1)
        @Max(1000)
        private Integer batchSize = 100;

        @Min(1)
        @Max(128000)
        private Integer maxTokens = 8192;

        @Min(1)
        @Max(300)
        private Integer timeout = 30;
    }
}
