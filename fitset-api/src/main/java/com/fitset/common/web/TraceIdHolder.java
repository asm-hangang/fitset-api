package com.fitset.common.web;

import java.util.UUID;

public final class TraceIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceIdHolder() {
    }

    public static void set(String traceId) {
        HOLDER.set(traceId);
    }

    public static String get() {
        String traceId = HOLDER.get();
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
            HOLDER.set(traceId);
        }
        return traceId;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
