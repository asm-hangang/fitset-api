package com.fitset.common.web;

import java.util.UUID;

/**
 * 요청 단위 traceId를 담는 ThreadLocal 홀더.
 * {@link TraceIdFilter}가 요청 시작 시 채우고 종료 시 비운다.
 */
public final class TraceIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceIdHolder() {
    }

    public static void set(String traceId) {
        HOLDER.set(traceId);
    }

    public static String get() {
        String traceId = HOLDER.get();
        return traceId != null ? traceId : UUID.randomUUID().toString();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
