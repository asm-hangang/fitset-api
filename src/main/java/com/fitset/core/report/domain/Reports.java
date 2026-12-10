package com.fitset.core.report.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record Reports(List<Report> values) {

    public Reports {
        values = List.copyOf(values);
    }

    public void handle(ReportStatus status, UUID adminId, @Nullable String memo, Instant now) {
        values.forEach(report -> report.handle(status, adminId, memo, now));
    }
}
