package com.aicompanion.application.service.monitor;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * LLM监控指标
 */
@Component
@RequiredArgsConstructor
public class LLMMetrics {

    private final MeterRegistry meterRegistry;

    private final ConcurrentHashMap<String, Counter> failureCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Timer> successTimers = new ConcurrentHashMap<>();

    public void recordSuccess(String providerName, long durationMs) {
        Timer timer = successTimers.computeIfAbsent(
                "llm." + providerName + ".success",
                key -> Timer.builder(key)
                        .description("LLM成功调用耗时")
                        .register(meterRegistry)
        );
        timer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void recordFailure(String providerName) {
        Counter counter = failureCounters.computeIfAbsent(
                "llm." + providerName + ".failure",
                key -> Counter.builder(key)
                        .description("LLM失败调用次数")
                        .register(meterRegistry)
        );
        counter.increment();
    }

    public void recordProviderSwitch(String from, String to) {
        Counter.builder("llm.provider.switch")
                .description("供应商切换次数")
                .tag("from", from)
                .tag("to", to)
                .register(meterRegistry)
                .increment();
    }
}
