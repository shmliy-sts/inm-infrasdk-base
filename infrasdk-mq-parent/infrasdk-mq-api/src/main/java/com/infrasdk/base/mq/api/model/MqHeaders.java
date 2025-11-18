package com.infrasdk.base.mq.api.model;

/**
 * 统一的 header key 常量（TraceId 等）。
 */
public final class MqHeaders {
    public static final String TRACE_ID = "traceId";
    public static final String ORIGINAL_TOPIC = "originalTopic";
    public static final String ORIGINAL_GROUP = "originalGroup";
    private MqHeaders() {
    }
}
