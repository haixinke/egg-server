package com.aicompanion.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * AI模型配置统一管理
 *
 * <p>职责：
 * <ul>
 *   <li>启用LlmProperties和EmbeddingProperties配置绑定</li>
 *   <li>在启动时验证配置完整性</li>
 *   <li>提供统一的配置访问入口</li>
 * </ul>
 *
 * @see LlmProperties
 * @see EmbeddingProperties
 */
@Data
@Configuration
@EnableConfigurationProperties({
    LlmProperties.class,
    EmbeddingProperties.class
})
public class AiModelProperties {

    private final LlmProperties llm;
    private final EmbeddingProperties embedding;

    /**
     * 构造函数（Spring自动注入）
     *
     * @param llm LLM配置属性
     * @param embedding Embedding配置属性
     */
    public AiModelProperties(LlmProperties llm, EmbeddingProperties embedding) {
        this.llm = llm;
        this.embedding = embedding;
    }

    /**
     * 验证配置完整性
     */
    @PostConstruct
    public void validate() {
        // 验证LLM配置
        if (llm == null) {
            throw new IllegalStateException("LLM配置不能为空");
        }
        llm.validate();

        // 验证Embedding配置
        if (embedding == null) {
            throw new IllegalStateException("Embedding配置不能为空");
        }
        embedding.validate();
    }
}
