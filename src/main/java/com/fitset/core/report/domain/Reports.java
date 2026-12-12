package com.fitset.core.report.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record Reports(List<Report> values) {

    public Reports {
        values = List.copyOf(values);
    }

    public List<UUID> reporterIds() {
        return values.stream().map(Report::getReporterId).distinct().toList();
    }

    public List<UUID> handlerIds() {
        return values.stream()
                .map(Report::getHandledBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public ReportResolution handle(ReportStatus status, UUID adminId, @Nullable String memo, Instant now) {
        if (values.isEmpty()) {
            return ReportResolution.KEEP_TARGET;
        }
        Report first = values.getFirst();
        for (Report report : values) {
            report.verifyReceived();
            if (report.getTargetType() != first.getTargetType()
                    || !report.getTargetId().equals(first.getTargetId())) {
                throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
            }
        }
        values.forEach(report -> report.handle(status, adminId, memo, now));
        return ReportResolution.of(status, first.getTargetType());
    }
}
