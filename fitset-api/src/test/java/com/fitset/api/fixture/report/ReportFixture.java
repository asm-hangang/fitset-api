package com.fitset.api.fixture.report;

import com.fitset.api.report.controller.dto.CreateReportRequest;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import java.util.UUID;

public final class ReportFixture {

    private ReportFixture() {}

    public static CreateReportRequest request(ReportTargetType targetType, UUID targetId) {
        return new CreateReportRequest(targetType, targetId, ReportReason.SPAM, null);
    }

    public static Report report(UUID reporterId, ReportTargetType targetType, UUID targetId, UUID targetUserId) {
        return new Report(reporterId, targetType, targetId, targetUserId,
                "이주한", null, "광고 링크 도배", ReportReason.SPAM, null);
    }

    public static Report commentReport(UUID reporterId, UUID targetUserId) {
        return new Report(reporterId, ReportTargetType.COMMENT, UUID.randomUUID(), targetUserId,
                "헬린이", null, "광고 링크 도배", ReportReason.OTHER, "같은 댓글을 여러 피드에 남김");
    }
}
