package com.aicompanion.infrastructure.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 分布式ID生成器（雪花算法）
 * 用于生成全局唯一的消息ID、订单ID等
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class IdGenerator {

    // 起始时间戳（2024-01-01 00:00:00）
    private static final long EPOCH = 1704067200000L;

    // 各部分位数
    private static final long SEQUENCE_BITS = 12L;
    private static final long WORKER_ID_BITS = 10L;
    private static final long MAX_WORKER_ID = (1L << WORKER_ID_BITS) - 1;
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = WORKER_ID_BITS + SEQUENCE_BITS;

    private final long workerId;
    private final long datacenterId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    /**
     * 构造函数
     * 从环境变量或系统属性读取workerId和datacenterId
     */
    public IdGenerator() {
        // 从环境变量读取，默认值为0
        this.workerId = Long.getLong("worker.id", 0L) & MAX_WORKER_ID;
        this.datacenterId = Long.getLong("datacenter.id", 0L) & MAX_WORKER_ID;
        log.info("IdGenerator initialized with workerId={}, datacenterId={}", workerId, datacenterId);
    }

    /**
     * 构造函数（手动指定workerId和datacenterId）
     *
     * @param workerId     工作机器ID
     * @param datacenterId 数据中心ID
     */
    public IdGenerator(long workerId, long datacenterId) {
        this.workerId = workerId & MAX_WORKER_ID;
        this.datacenterId = datacenterId & MAX_WORKER_ID;
    }

    /**
     * 生成下一个ID（线程安全）
     *
     * @return ID
     */
    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis() - EPOCH;

        // 时钟回拨检查
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= 5) {
                // 如果时钟回拨时间小于5ms，等待时钟追上
                try {
                    Thread.sleep(5);
                    timestamp = System.currentTimeMillis() - EPOCH;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Clock moved backwards, thread interrupted", e);
                }
            } else {
                // 时钟回拨超过5ms，抛出异常
                throw new RuntimeException("Clock moved backwards. Refusing to generate ID");
            }
        }

        // 同一毫秒内，序列号自增
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & ((1L << SEQUENCE_BITS) - 1);
            // 序列号溢出，等待下一毫秒
            if (sequence == 0) {
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            // 新的毫秒，序列号重置为0
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        // 组装ID：时间戳 + 数据中心ID + 工作机器ID + 序列号
        return (timestamp << TIMESTAMP_SHIFT)
                | (datacenterId << (WORKER_ID_SHIFT + WORKER_ID_BITS))
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 生成字符串格式的ID
     *
     * @return ID字符串
     */
    public String nextIdStr() {
        return String.valueOf(nextId());
    }

    /**
     * 解析ID获取时间戳
     *
     * @param id ID
     * @return 时间戳（毫秒）
     */
    public static long parseTimestamp(long id) {
        return (id >> TIMESTAMP_SHIFT) + EPOCH;
    }

    /**
     * 解析ID获取工作机器ID
     *
     * @param id ID
     * @return 工作机器ID
     */
    public static long parseWorkerId(long id) {
        return (id >> WORKER_ID_SHIFT) & MAX_WORKER_ID;
    }

    /**
     * 解析ID获取序列号
     *
     * @param id ID
     * @return 序列号
     */
    public static long parseSequence(long id) {
        return id & ((1L << SEQUENCE_BITS) - 1);
    }

    /**
     * 等待下一毫秒
     *
     * @param lastTimestamp 上次时间戳
     * @return 新的时间戳
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis() - EPOCH;
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis() - EPOCH;
        }
        return timestamp;
    }
}
