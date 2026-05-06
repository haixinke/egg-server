package com.aicompanion.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务配置类
 * <p>
 * 配置专用的线程池，用于处理不同的异步任务
 * </p>
 *
 * @author AI Companion Team
 */
@Slf4j
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * AI成长任务线程池
     * <p>
     * 专门用于处理AI成长逻辑的线程池，避免影响主对话流程
     * </p>
     *
     * @return 线程池执行器
     */
    @Bean(name = "growthTaskExecutor")
    public Executor growthTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数：2（成长任务不是高频操作）
        executor.setCorePoolSize(2);

        // 最大线程数：4（处理突发流量）
        executor.setMaxPoolSize(4);

        // 队列容量：50（避免内存溢出）
        executor.setQueueCapacity(50);

        // 线程名前缀：growth-（便于日志追踪）
        executor.setThreadNamePrefix("growth-");

        // 线程空闲时间：60秒（核心线程外的线程空闲时间）
        executor.setKeepAliveSeconds(60);

        // 拒绝策略：CallerRunsPolicy（队列满时由调用线程执行，避免任务丢失）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 等待所有任务完成后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        // 初始化线程池
        executor.initialize();

        log.info("AI成长任务线程池初始化完成: corePoolSize={}, maxPoolSize={}, queueCapacity={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }

    /**
     * 记忆提取任务线程池（如果尚未配置）
     * <p>
     * 用于异步处理记忆提取和向量化
     * </p>
     *
     * @return 线程池执行器
     */
    @Bean(name = "memoryTaskExecutor")
    public Executor memoryTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数：4（记忆提取相对频繁）
        executor.setCorePoolSize(4);

        // 最大线程数：16（处理高并发）
        executor.setMaxPoolSize(16);

        // 队列容量：100
        executor.setQueueCapacity(100);

        // 线程名前缀
        executor.setThreadNamePrefix("memory-");

        // 拒绝策略
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 优雅关闭
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        // 初始化
        executor.initialize();

        log.info("记忆任务线程池初始化完成: corePoolSize={}, maxPoolSize={}, queueCapacity={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }

    /**
     * 消息异步任务线程池
     * <p>
     * 用于异步处理记忆提取等消息相关任务
     * </p>
     *
     * @return 线程池执行器
     */
    @Bean(name = "messageTaskExecutor")
    public Executor messageTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数：4
        executor.setCorePoolSize(4);

        // 最大线程数：16
        executor.setMaxPoolSize(16);

        // 队列容量：100
        executor.setQueueCapacity(100);

        // 线程名前缀
        executor.setThreadNamePrefix("message-async-");

        // 拒绝策略
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 优雅关闭
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        // 初始化
        executor.initialize();

        log.info("消息异步任务线程池初始化完成: corePoolSize={}, maxPoolSize={}, queueCapacity={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }
}
