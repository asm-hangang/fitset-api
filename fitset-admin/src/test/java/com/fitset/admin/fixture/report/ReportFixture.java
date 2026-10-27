package com.fitset.admin.fixture.report;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import java.util.UUID;

public final class ReportFixture {

    private ReportFixture() {}

    public static Report report(UUID reporterId, ReportTargetType targetType, UUID targetId, UUID targetUserId) {
        return new Report(reporterId, targetType, targetId, targetUserId,
                "이주한", null, "광고 링크 도배", ReportReason.SPAM, null);
    }
}
