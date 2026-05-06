package com.aicompanion.application.service.impl.emotion;

import com.aicompanion.application.config.EmotionAnalysisProperties;
import com.aicompanion.application.service.emotion.EmotionAnalyzer;
import com.aicompanion.application.service.emotion.EmotionTypes;
import com.aicompanion.application.service.llm.LLMMessage;
import com.aicompanion.application.service.llm.LLMProvider;
import com.aicompanion.application.service.llm.LLMProviderManager;
import com.aicompanion.application.service.llm.LLMRequest;
import com.aicompanion.application.service.llm.LLMResponse;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.Message;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * LLM情绪分析器
 *
 * 调用LLM结合对话上下文进行情绪分析，准确度高于关键词匹配
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class LLMEmotionAnalyzer implements EmotionAnalyzer {

    private final LLMProviderManager llmProviderManager;
    private final EmotionAnalysisProperties properties;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT_TEMPLATE = """
            你是一个情绪分析专家。根据用户最近的对话上下文，分析用户当前的情绪状态。

            请严格按照以下JSON格式输出，不要输出任何其他内容：
            {"emotionType":"happy","emotionScore":0.8,"reason":"用户提到升职了，语气非常开心","confidence":0.9}

            情绪类型可选值：
            %s

            规则：
            1. emotionScore 范围 0-1，表示情绪强度
            2. confidence 范围 0-1，表示你的分析置信度
            3. reason 用简短的一句话说明判断依据
            4. 必须结合上下文综合判断，不要只看表面用词
            """;

    public LLMEmotionAnalyzer(LLMProviderManager llmProviderManager,
                              EmotionAnalysisProperties properties,
                              ObjectMapper objectMapper) {
        this.llmProviderManager = llmProviderManager;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public EmotionAnalysis analyze(String userMessage, List<Message> recentHistory) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            return buildNeutral("消息为空");
        }

        try {
            String contextText = buildContextText(userMessage, recentHistory);

            List<LLMMessage> messages = Arrays.asList(
                    LLMMessage.system(buildSystemPrompt()),
                    LLMMessage.user(contextText)
            );

            // 使用LLMProviderManager获取Provider（自动故障转移）
            LLMProvider emotionLlmProvider = llmProviderManager.getProvider(
                    com.aicompanion.application.service.llm.LLMScene.EMOTION
            );

            EmotionAnalysisProperties.LlmConfig llmConfig = properties.getLlm();
            LLMRequest request = LLMRequest.builder()
                    .model(llmConfig.getEffectiveModel())
                    .messages(messages)
                    .temperature(llmConfig.getEffectiveTemperature())
                    .maxTokens(llmConfig.getEffectiveMaxTokens())
                    .build();

            long start = System.currentTimeMillis();
            LLMResponse response = emotionLlmProvider.chat(request);
            log.info("[PERF]     情绪分析-LLM API调用(provider={}, model={}): {}ms",
                    llmConfig.getProvider(), llmConfig.getEffectiveModel(), System.currentTimeMillis() - start);

            return parseResponse(response.getContent());

        } catch (Exception e) {
            log.warn("LLM情绪分析失败，返回中性结果: {}", e.getMessage());
            return buildNeutral("LLM分析失败: " + e.getMessage());
        }
    }

    @Override
    public String getType() {
        return "llm";
    }

    /**
     * 根据EmotionTypes常量动态构建系统提示词
     */
    private String buildSystemPrompt() {
        String emotionList = EmotionTypes.ALL_TYPES.stream()
                .map(type -> "- " + type + ": " + EmotionTypes.getChineseLabel(type))
                .collect(Collectors.joining("\n"));
        return SYSTEM_PROMPT_TEMPLATE.formatted(emotionList);
    }

    /**
     * 构建包含上下文的用户消息
     */
    private String buildContextText(String userMessage, List<Message> recentHistory) {
        StringBuilder sb = new StringBuilder();

        if (recentHistory != null && !recentHistory.isEmpty()) {
            sb.append("【最近对话】\n");
            List<Message> sorted = recentHistory.stream()
                    .filter(msg -> msg.getCreatedAt() != null)
                    .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                    .collect(Collectors.toList());

            for (Message msg : sorted) {
                String role = msg.isFromUser() ? "用户" : "AI";
                sb.append(role).append("：").append(msg.getContent()).append("\n");
            }
            sb.append("\n");
        }

        sb.append("【最新消息】\n");
        sb.append("用户：").append(userMessage);

        return sb.toString();
    }

    /**
     * 解析LLM返回的JSON
     */
    private EmotionAnalysis parseResponse(String content) {
        if (content == null || content.isBlank()) {
            return buildNeutral("LLM返回为空");
        }

        try {
            // 提取JSON（LLM可能包裹在markdown代码块中）
            String jsonStr = extractJson(content);
            JsonNode node = objectMapper.readTree(jsonStr);

            String emotionType = node.path("emotionType").asText("neutral");
            double emotionScore = Math.max(0.0, Math.min(1.0, node.path("emotionScore").asDouble(0.3)));
            double confidence = Math.max(0.0, Math.min(1.0, node.path("confidence").asDouble(0.5)));
            String reason = node.path("reason").asText("");

            log.debug("LLM情绪分析结果: type={}, score={}, confidence={}, reason={}",
                    emotionType, emotionScore, confidence, reason);

            return EmotionAnalysis.builder()
                    .emotionType(emotionType)
                    .emotionScore(emotionScore)
                    .confidence(confidence)
                    .reason(reason)
                    .analyzerType(getType())
                    .build();

        } catch (JsonProcessingException e) {
            log.warn("解析LLM情绪分析结果失败: content={}, error={}", content, e.getMessage());
            return buildNeutral("JSON解析失败");
        }
    }

    /**
     * 从LLM输出中提取JSON字符串
     */
    private String extractJson(String content) {
        String trimmed = content.trim();

        // 尝试提取markdown代码块中的JSON
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            int lastBackticks = trimmed.lastIndexOf("```");
            if (lastBackticks > 0) {
                trimmed = trimmed.substring(0, lastBackticks);
            }
            return trimmed.trim();
        }

        // 尝试直接找到JSON对象
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }

        return trimmed;
    }

    private EmotionAnalysis buildNeutral(String reason) {
        return EmotionAnalysis.builder()
                .emotionType("neutral")
                .emotionScore(0.3)
                .confidence(0.3)
                .reason(reason)
                .analyzerType(getType())
                .build();
    }
}
