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
 * LLM配置属性（从YML绑定）
 */
@Data
@Validated
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    @NotBlank(message = "主供应商不能为空")
    private String primary;

    private List<String> fallback = new ArrayList<>();

    @Valid
    private TimeoutConfig timeout = new TimeoutConfig();

    @Valid
    private FailureHandlingConfig failureHandling = new FailureHandlingConfig();

    @NotNull(message = "供应商配置不能为空")
    @Size(min = 1, message = "至少配置一个供应商")
    private Map<String, ProviderConfig> providers = new HashMap<>();

    public Optional<ProviderConfig> getProviderConfig(String providerName) {
        return Optional.ofNullable(providers.get(providerName));
    }

    public Optional<ProviderConfig> getPrimaryProviderConfig() {
        return getProviderConfig(primary);
    }

    public void validate() {
        if (!providers.containsKey(primary)) {
            throw new IllegalStateException("主供应商配置不存在: " + primary);
        }

        for (String fallbackName : fallback) {
            if (!providers.containsKey(fallbackName)) {
                throw new IllegalStateException("备用供应商配置不存在: " + fallbackName);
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
        private Integer maxRetries = 3;

        @DurationUnit(ChronoUnit.MILLIS)
        private Duration retryDelay = Duration.ofMillis(1000);

        private Boolean logFailures = true;
    }

    @Data
    public static class ProviderConfig {
        @NotBlank(message = "API密钥不能为空")
        private String apiKey;

        private String apiUrl;

        @NotNull
        @Size(min = 1, message = "至少配置一个模型")
        private Map<String, String> models = new HashMap<>();

        @DecimalMin("0.0")
        @DecimalMax("2.0")
        private Double temperature = 0.7;

        @Min(1)
        @Max(128000)
        private Integer maxTokens = 1024;

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        private Double topP = 0.9;

        @Min(1)
        @Max(300)
        private Integer timeout = 30;

        @Min(0)
        @Max(10)
        private Integer maxRetries = 3;

        public String getModel(String scenario) {
            if (models.isEmpty()) {
                throw new IllegalStateException("模型配置为空，无法获取模型");
            }
            String model = models.get(scenario);
            if (model != null) {
                return model;
            }
            // 返回第一个可用模型作为fallback
            return models.values().iterator().next();
        }

        public String getDefaultModel() {
            if (models.isEmpty()) {
                throw new IllegalStateException("模型配置为空，无法获取默认模型");
            }
            return models.getOrDefault("chat", models.values().iterator().next());
        }
    }
}
