package com.infrasdk.base.mq.core.common;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * ；若没有 Micrometer 也不影响运行（可在 starter 里注入 null）。
 */
public class MqMetrics {

    private final MeterRegistry registry;
    private final ConcurrentMap<String, Counter> counters = new ConcurrentHashMap<>();

    public MqMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    private void inc(String name, String topic, String group) {
        if (registry == null) return; // 无 Micrometer 时直接忽略
        String key = name + "|" + topic + "|" + group;
        counters.computeIfAbsent(key, k ->
                Counter.builder(name)
                        .tag("topic", topic == null ? "unknown" : topic)
                        .tag("group", group == null ? "unknown" : group)
                        .register(registry)
        ).increment();
    }

    public void consumeSuccess(String topic, String group) {
        inc("infrasdk.mq.consume.success", topic, group);
    }

    public void consumeFail(String topic, String group) {
        inc("infrasdk.mq.consume.fail", topic, group);
    }

    public void consumeDlq(String topic, String group) {
        inc("infrasdk.mq.consume.dlq", topic, group);
    }
}
