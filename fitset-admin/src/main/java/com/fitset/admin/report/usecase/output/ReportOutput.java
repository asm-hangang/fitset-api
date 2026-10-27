package com.fitset.admin.report.usecase.output;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.user.UserProfile;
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
