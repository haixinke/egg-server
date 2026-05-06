package com.aicompanion.application.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 情绪分析配置
 *
 * @author AI Companion Team
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "emotion")
public class EmotionAnalysisProperties {

    /**
     * 分析器类型：keyword / llm / hybrid
     */
    private String analyzerType = "hybrid";

    /**
     * LLM分析器配置
     */
    private LlmConfig llm = new LlmConfig();

    /**
     * 上下文配置
     */
    private ContextConfig context = new ContextConfig();

    @Data
    public static class LlmConfig {
        /**
         * 情绪分析使用的 LLM 提供商（zhipu | doubao）
         */
        private String provider = "zhipu";

        /**
         * 智谱AI配置（向后兼容，当 provider=zhipu 时使用）
         */
        private String model = "glm-4-flash";
        private double temperature = 0.1;
        private int maxTokens = 200;
        private int timeoutMs = 1500;

        /**
         * 豆包配置（当 provider=doubao 时使用）
         */
        private DoubaoConfig doubao = new DoubaoConfig();

        /**
         * LLM分析置信度过低时的降级阈值
         */
        private double fallbackConfidenceThreshold = 0.3;

        /**
         * 根据当前 provider 配置获取实际使用的模型名
         */
        public String getEffectiveModel() {
            if ("doubao".equalsIgnoreCase(provider)) {
                return doubao.getModel();
            }
            return model;
        }

        /**
         * 根据当前 provider 配置获取实际使用的温度参数
         */
        public double getEffectiveTemperature() {
            if ("doubao".equalsIgnoreCase(provider)) {
                return doubao.getTemperature();
            }
            return temperature;
        }

        /**
         * 根据当前 provider 配置获取实际使用的 maxTokens
         */
        public int getEffectiveMaxTokens() {
            if ("doubao".equalsIgnoreCase(provider)) {
                return doubao.getMaxTokens();
            }
            return maxTokens;
        }

        /**
         * 根据当前 provider 配置获取实际使用的超时时间
         */
        public int getEffectiveTimeoutMs() {
            if ("doubao".equalsIgnoreCase(provider)) {
                return doubao.getTimeoutMs();
            }
            return timeoutMs;
        }
    }

    @Data
    public static class DoubaoConfig {
        private String model = "doubao-lite-32k";
        private double temperature = 0.1;
        private int maxTokens = 200;
        private int timeoutMs = 1500;
    }

    @Data
    public static class ContextConfig {
        /**
         * 传入的最近消息数量
         */
        private int historyCount = 5;
    }
}
