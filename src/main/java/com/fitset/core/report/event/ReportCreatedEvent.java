package com.fitset.core.report.event;

import com.fitset.core.report.domain.Report;

public record ReportCreatedEvent(
        Report report
) {
}
