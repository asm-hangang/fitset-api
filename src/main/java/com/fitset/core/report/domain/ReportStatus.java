package com.fitset.core.report.domain;

public enum ReportStatus {
    RECEIVED,
    RESOLVED,
    DISMISSED;

    public boolean removesTarget() {
        return this == RESOLVED;
    }
}
