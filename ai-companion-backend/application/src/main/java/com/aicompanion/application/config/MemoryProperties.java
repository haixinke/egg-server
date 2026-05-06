package com.aicompanion.application.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 记忆系统配置属性
 *
 * @author AI Companion Team
 */
@Data
@Component
@ConfigurationProperties(prefix = "memory")
public class MemoryProperties {

    /**
     * 自动提取配置
     */
    private AutoExtract autoExtract = new AutoExtract();

    /**
     * 记忆检索配置
     */
    private Retrieval retrieval = new Retrieval();

    /**
     * 提取配置
     */
    private Extraction extraction = new Extraction();

    @Data
    public static class AutoExtract {
        /**
         * 是否自动提取记忆
         */
        private boolean enabled = true;

        /**
         * 是否异步执行
         */
        private boolean async = true;
    }

    @Data
    public static class Retrieval {
        /**
         * 默认检索Top-K条记忆
         */
        private int topK = 5;

        /**
         * 最小相似度阈值
         */
        private double minSimilarity = 0.7;
    }

    @Data
    public static class Extraction {
        private Llm llm = new Llm();
        private Hybrid hybrid = new Hybrid();
        private Importance importance = new Importance();

        @Data
        public static class Llm {
            private int timeout = 30;
            private int maxRetries = 2;
        }

        @Data
        public static class Hybrid {
            private boolean useLlm = true;
            private int maxMemoriesPerTurn = 5;
        }

        @Data
        public static class Importance {
            private double defaultFact = 0.5;
            private double defaultEmotion = 0.6;
            private double defaultEvent = 0.7;
        }
    }
}
