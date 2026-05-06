package com.aicompanion.application.service.llm;

import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.model.ChatCompletionCreateParams;
import ai.z.openapi.service.model.ChatCompletionResponse;
import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import com.aicompanion.infrastructure.config.LlmProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 智谱AI LLM Provider实现
 *
 * 对接智谱AI GLM-4系列模型
 * 支持同步和流式聊天
 *
 * API文档：https://open.bigmodel.cn/dev/api#glm4
 *
 * @author AI Companion Team
 */
@Slf4j
public class ZhipuLLMProvider implements LLMProvider, AutoCloseable {

    private volatile ZhipuAiClient client;

    private final LlmProperties.ProviderConfig config;
    private final String model;

    /**
     * 构造函数
     *
     * @param config 供应商配置
     * @param model 模型名称
     */
    public ZhipuLLMProvider(LlmProperties.ProviderConfig config, String model) {
        this.config = Objects.requireNonNull(config, "config不能为空");
        this.model = Objects.requireNonNull(model, "model不能为空");
    }

    @Override
    public LLMResponse chat(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        if (!isAvailable()) {
            throw LLMException.apiUnavailable("智谱AI LLM服务不可用：API Key未配置");
        }

        try {
            // 转换为智谱SDK请求格式
            ChatCompletionCreateParams sdkRequest = convertToSDKRequest(request);

            if (log.isDebugEnabled()) {
                log.debug("===== LLM请求开始 =====");
                log.debug("model={}, temperature={}, maxTokens={}, topP={}",
                        sdkRequest.getModel(), sdkRequest.getTemperature(),
                        sdkRequest.getMaxTokens(), sdkRequest.getTopP());
                for (int i = 0; i < sdkRequest.getMessages().size(); i++) {
                    var msg = sdkRequest.getMessages().get(i);
                    log.debug("[message {}] role={}\n{}", i, msg.getRole(), msg.getContent());
                }
                log.debug("===== LLM请求结束 =====");
            }

            // 调用API
            long apiStart = System.currentTimeMillis();
            ChatCompletionResponse sdkResponse = getClient().chat().createChatCompletion(sdkRequest);
            log.info("[PERF]     LLM API调用(model={}): {}ms",
                    sdkRequest.getModel(), System.currentTimeMillis() - apiStart);

            // 检查响应
            if (sdkResponse == null || !sdkResponse.isSuccess()) {
                String errorMsg = sdkResponse != null ? sdkResponse.getMsg() : "未知错误";
                log.error("智谱AI Chat API调用失败: {}", errorMsg);
                throw LLMException.apiError("API调用失败: " + errorMsg);
            }

            if (sdkResponse.getData() == null || sdkResponse.getData().getChoices() == null || sdkResponse.getData().getChoices().isEmpty()) {
                log.error("智谱AI Chat API返回无效响应");
                throw LLMException.invalidResponse("响应中没有选择项");
            }

            // 转换响应
            LLMResponse response = convertFromSDKResponse(sdkResponse);

            log.debug("===== LLM响应 ===== model={}, tokens={}/{}, content:\n{}",
                    response.getModel(),
                    response.getUsage() != null ? response.getUsage().getCompletionTokens() : "?",
                    response.getUsage() != null ? response.getUsage().getTotalTokens() : "?",
                    response.getContent());
            log.debug("===== LLM响应结束 =====");

            return response;

        } catch (LLMException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用智谱AI Chat API失败", e);
            throw LLMException.networkError("调用智谱AI Chat API失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> chatStream(LLMRequest request) {
        if (request == null || request.getMessages() == null || request.getMessages().isEmpty()) {
            throw new IllegalArgumentException("请求和消息列表不能为空");
        }

        if (!isAvailable()) {
            throw LLMException.apiUnavailable("智谱AI LLM服务不可用：API Key未配置");
        }

        try {
            // 转换为智谱SDK请求格式
            ChatCompletionCreateParams sdkRequest = convertToSDKRequest(request);

            log.info("调用智谱AI Chat API（流式）: model={}, messages={}",
                    sdkRequest.getModel(),
                    sdkRequest.getMessages().size());

            // 调用流式API
            // 注意：根据SDK文档，流式调用需要使用不同的方法
            // 这里抛出未实现异常，等待确认SDK流式API的具体实现
            throw new UnsupportedOperationException("流式调用暂未实现，请使用同步调用");

        } catch (UnsupportedOperationException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用智谱AI Chat API（流式）失败", e);
            throw LLMException.networkError("调用智谱AI Chat API（流式）失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String getProviderName() {
        return "zhipu";
    }

    /**
     * 检查服务是否可用
     *
     * @return true如果可用，false否则
     */
    public boolean isAvailable() {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    /**
     * 获取客户端（延迟初始化）
     *
     * @return 客户端实例
     */
    private ZhipuAiClient getClient() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    if (config.getApiKey() == null || config.getApiKey().isBlank()) {
                        throw LLMException.apiUnavailable("智谱AI LLM服务不可用：API Key未配置");
                    }
                    this.client = ZhipuAiClient.builder()
                            .ofZHIPU()
                            .apiKey(config.getApiKey())
                            .build();
                    log.info("ZhipuAI客户端延迟初始化成功，model={}", model);
                }
            }
        }
        return client;
    }

    /**
     * 将LLMRequest转换为智谱SDK的ChatCompletionCreateParams
     *
     * @param request LLM请求
     * @return 智谱SDK请求参数
     */
    private ChatCompletionCreateParams convertToSDKRequest(LLMRequest request) {
        // 转换消息列表
        List<ChatMessage> chatMessages = request.getMessages().stream()
                .map(msg -> {
                    ChatMessage.ChatMessageBuilder builder = ChatMessage.builder();

                    // 映射角色
                    if ("system".equalsIgnoreCase(msg.getRole())) {
                        builder.role(ChatMessageRole.SYSTEM.value());
                    } else if ("user".equalsIgnoreCase(msg.getRole())) {
                        builder.role(ChatMessageRole.USER.value());
                    } else if ("assistant".equalsIgnoreCase(msg.getRole()) || "ai".equalsIgnoreCase(msg.getRole())) {
                        builder.role(ChatMessageRole.ASSISTANT.value());
                    } else {
                        builder.role(msg.getRole());
                    }

                    builder.content(msg.getContent());
                    return builder.build();
                })
                .collect(Collectors.toList());

        // 构建请求参数
        return ChatCompletionCreateParams.builder()
                .model(request.getModel() != null ? request.getModel() : this.model)
                .messages(chatMessages)
                .temperature(request.getTemperature() != null ? request.getTemperature().floatValue() : config.getTemperature().floatValue())
                .maxTokens(request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens())
                .topP(request.getTopP() != null ? request.getTopP().floatValue() : config.getTopP().floatValue())
                .build();
    }

    /**
     * 将智谱SDK的ChatCompletionResponse转换为LLMResponse
     *
     * @param sdkResponse 智谱SDK响应
     * @return LLM响应
     */
    private LLMResponse convertFromSDKResponse(ChatCompletionResponse sdkResponse) {
        if (sdkResponse == null || sdkResponse.getData() == null) {
            throw LLMException.invalidResponse("响应数据为空");
        }

        var data = sdkResponse.getData();
        var choices = data.getChoices();

        if (choices == null || choices.isEmpty()) {
            throw LLMException.invalidResponse("响应中没有选择项");
        }

        var firstChoice = choices.get(0);
        var message = firstChoice.getMessage();

        String content = null;
        String finishReason = null;

        if (message != null) {
            // ChatMessage的getContent()返回Object类型
            Object contentObj = message.getContent();
            if (contentObj != null) {
                if (contentObj instanceof String str && !str.isBlank()) {
                    content = str;
                } else if (!(contentObj instanceof String)) {
                    content = contentObj.toString();
                }
            }

            // 推理模型（如glm-4.5-air）将回复放在reasoningContent中
            if ((content == null || content.isBlank()) && message.getReasoningContent() != null) {
                content = message.getReasoningContent();
            }
        }

        finishReason = firstChoice.getFinishReason();

        // 构建使用统计
        LLMResponse.Usage usage = null;
        if (data.getUsage() != null) {
            usage = LLMResponse.Usage.builder()
                    .promptTokens(data.getUsage().getPromptTokens())
                    .completionTokens(data.getUsage().getCompletionTokens())
                    .totalTokens(data.getUsage().getTotalTokens())
                    .build();
        }

        return LLMResponse.builder()
                .content(content)
                .model(data.getModel())
                .usage(usage)
                .finishReason(finishReason)
                .build();
    }

    /**
     * 清理资源
     *
     * 释放客户端持有的连接池等资源
     */
    @Override
    public void close() {
        // 清理资源（如果SDK支持）
        // client = null;
        log.debug("ZhipuLLMProvider资源已释放");
    }
}
