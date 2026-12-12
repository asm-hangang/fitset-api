package com.fitset.core.report.domain;

public enum ReportResolution {
    REMOVE_FEED,
    REMOVE_COMMENT,
    KEEP_TARGET;

    public static ReportResolution of(ReportStatus status, ReportTargetType type) {
        if (!status.removesTarget()) {
            return KEEP_TARGET;
        }
        return switch (type) {
            case FEED -> REMOVE_FEED;
            case COMMENT -> REMOVE_COMMENT;
            case USER -> KEEP_TARGET;
        };
    }
}
