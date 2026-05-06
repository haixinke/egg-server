package com.aicompanion.infrastructure.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * WebClient配置类
 *
 * 配置连接池、超时、重试策略等
 * 用于外部API调用（智谱AI Embedding、LLM等）
 *
 * @author AI Companion Team
 */
@Slf4j
@Configuration
public class WebClientConfig {

    @Value("${webclient.connection.max-connections:100}")
    private int maxConnections;

    @Value("${webclient.connection.max-idle-time:20000}")
    private int maxIdleTimeMs;

    @Value("${webclient.connection.connect-timeout:5000}")
    private int connectTimeoutMs;

    @Value("${webclient.connection.read-timeout:30000}")
    private int readTimeoutMs;

    @Value("${webclient.connection.write-timeout:10000}")
    private int writeTimeoutMs;

    /**
     * 配置WebClient.Builder，用于注入到各个Service
     *
     * 连接池配置：
     * - 最大连接数：100（适合中等并发场景）
     * - 最大空闲时间：20秒（避免长时间占用连接）
     * - 连接超时：5秒（快速失败）
     * - 读写超时：30秒/10秒（适应API响应时间）
     *
     * @return WebClient.Builder实例
     */
    @Bean
    public WebClient.Builder webClientBuilder() {
        // 配置连接池
        ConnectionProvider connectionProvider = ConnectionProvider.builder("custom")
                .maxConnections(maxConnections)
                .maxIdleTime(Duration.ofMillis(maxIdleTimeMs))
                .pendingAcquireTimeout(Duration.ofSeconds(45))
                .pendingAcquireMaxCount(-1) // 无限制
                .maxLifeTime(Duration.ofSeconds(60))
                .build();

        // 配置HttpClient
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                .responseTimeout(Duration.ofMillis(readTimeoutMs))
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(writeTimeoutMs, TimeUnit.MILLISECONDS))
                );

        log.info("WebClient HttpClient配置完成: maxConnections={}, connectTimeout={}ms, readTimeout={}ms",
                maxConnections, connectTimeoutMs, readTimeoutMs);

        // 创建WebClient.Builder
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024)); // 10MB
    }
}
