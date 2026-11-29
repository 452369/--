package com.jubensha.store.common.util;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * traceId 工具：所有日志与响应都携带同一个 traceId，便于全链路排查。
 */
public final class TraceIdUtils {

    public static final String TRACE_ID = "traceId";

    private TraceIdUtils() {
    }

    public static String getTraceId() {
        String traceId = MDC.get(TRACE_ID);
        return traceId == null ? "" : traceId;
    }

    public static void setTraceId(String traceId) {
        MDC.put(TRACE_ID, traceId);
    }

    public static void clear() {
        MDC.remove(TRACE_ID);
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
