package com.fitset.report.usecase.output;

import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportReason;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.domain.ReportTargetType;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.UUID;

public record ReportOutput(
        UUID id,
        UUID reporterId,
        String reporterNickname,
        ReportTargetType targetType,
        UUID targetId,
        UUID targetUserId,
        String targetNickname,
        String targetTitle,
        String targetContent,
        ReportReason reason,
        String detail,
        ReportStatus status,
        Instant createdAt
) {

    public static ReportOutput of(Report report, UserProfile reporterProfile) {
        return new ReportOutput(
                report.getId(),
                report.getReporterId(),
                reporterProfile == null ? null : reporterProfile.getNickname(),
                report.getTargetType(),
                report.getTargetId(),
                report.getTargetUserId(),
                report.getTargetNickname(),
                report.getTargetTitle(),
                report.getTargetContent(),
                report.getReason(),
                report.getDetail(),
                report.getStatus(),
                report.getCreatedAt());
    }
}
