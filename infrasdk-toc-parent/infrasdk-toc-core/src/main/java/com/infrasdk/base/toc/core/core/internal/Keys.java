package com.infrasdk.base.toc.core.core.internal;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Redis Key 生成：带哈希标签的 {topic:slot}，可选分钟/秒时间桶
 */
public class Keys {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmm")
            .withZone(ZoneId.of("UTC"));

    private Keys() {
    }

    public static String store(String prefix, String topic, int slot, int bucketSec, long ts) {
        if (bucketSec <= 0) return prefix + ":{" + topic + ":" + slot + "}:store";
        String bucket = FMT.format(java.time.Instant.ofEpochMilli(ts));
        if (bucketSec < 60) bucket += "/" + (ts / 1000 % 60);
        return prefix + ":{" + topic + ":" + slot + "}:store:" + bucket;
    }

    public static String prepare(String prefix, String topic, int slot, int bucketSec, long ts) {
        if (bucketSec <= 0) return prefix + ":{" + topic + ":" + slot + "}:prepare";
        String bucket = FMT.format(java.time.Instant.ofEpochMilli(ts));
        if (bucketSec < 60) bucket += "/" + (ts / 1000 % 60);
        return prefix + ":{" + topic + ":" + slot + "}:prepare:" + bucket;
    }
}
