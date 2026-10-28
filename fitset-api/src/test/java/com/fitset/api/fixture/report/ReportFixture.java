package com.fitset.api.fixture.report;

import com.fitset.api.report.controller.dto.CreateReportRequest;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import java.util.UUID;

public final class ReportFixture {

    private ReportFixture() {}

    public static CreateReportRequest request(ReportTargetType targetType, UUID targetId) {
        return new CreateReportRequest(targetType, targetId, ReportReason.SPAM, null);
    }
}
