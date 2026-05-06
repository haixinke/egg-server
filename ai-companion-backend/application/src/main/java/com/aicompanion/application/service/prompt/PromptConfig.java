package com.aicompanion.application.service.prompt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 提示词构建器配置
 *
 * @author AI Companion Team
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "prompt")
public class PromptConfig {

    /**
     * 最大Token数（为系统提示词预留）
     */
    private int maxTokens = 5000;

    /**
     * 默认历史消息数量
     */
    private int defaultHistoryCount = 10;

    /**
     * 默认知识库条目数量
     */
    private int defaultKnowledgeCount = 3;

    /**
     * 中文Token转换比例（1个汉字约等于多少个Token）
     */
    private double chineseCharToTokenRatio = 2.0;

    /**
     * 英文Token转换比例（1个英文单词约等于多少个Token）
     */
    private double englishWordToTokenRatio = 1.3;

    /**
     * 提示词截断时保留的比例
     */
    private double truncateReserveRatio = 0.9;
}
