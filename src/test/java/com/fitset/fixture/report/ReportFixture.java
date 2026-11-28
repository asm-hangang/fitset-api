package com.fitset.fixture.report;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.dto.CreateReportRequest;
import java.time.Instant;
import java.util.UUID;

public final class ReportFixture {

    private ReportFixture() {}

    public static CreateReportRequest request(ReportTargetType targetType, UUID targetId) {
        return new CreateReportRequest(targetType, targetId, ReportReason.SPAM, null);
    }

    public static Report report(UUID reporterId, ReportTargetType targetType, UUID targetId, UUID targetUserId) {
        return new Report(
                reporterId, targetType, targetId, targetUserId, "이주한", null, "광고 링크 도배", ReportReason.SPAM, null);
    }

    public static Report report(
            UUID reporterId, ReportTargetType targetType, UUID targetId, UUID targetUserId, ReportStatus status) {
        Report report = report(reporterId, targetType, targetId, targetUserId);
        if (status != ReportStatus.RECEIVED) {
            report.handle(status, UUID.randomUUID(), null, Instant.now());
        }
        return report;
    }

    public static Report commentReport(UUID reporterId, UUID targetUserId) {
        return new Report(
                reporterId,
                ReportTargetType.COMMENT,
                UUID.randomUUID(),
                targetUserId,
                "헬린이",
                null,
                "광고 링크 도배",
                ReportReason.OTHER,
                "같은 댓글을 여러 피드에 남김");
    }
}
