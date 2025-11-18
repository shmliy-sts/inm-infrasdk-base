package com.infrasdk.base.mq.core.common;

import org.slf4j.MDC;

/**
 * 非侵入的 TraceId 放入/清理工具。
 */
public final class TraceMdc {
    private TraceMdc() {
    }

    public static void putTraceId(String traceId) {
        if (traceId != null && !traceId.isEmpty()) {
            MDC.put("traceId", traceId);
        }
    }

    public static void clear() {
        MDC.remove("traceId");
    }
}
