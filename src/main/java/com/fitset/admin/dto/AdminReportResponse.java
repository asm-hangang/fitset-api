package com.fitset.admin.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportReason;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.domain.ReportTargetType;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdminReportResponse(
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

    public static List<AdminReportResponse> ofAll(List<Report> reports, List<UserProfile> reporterProfiles) {
        Map<UUID, UserProfile> profileByUserId = reporterProfiles.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return reports.stream()
                .map(report -> of(report, profileByUserId.get(report.getReporterId())))
                .toList();
    }

    private static AdminReportResponse of(Report report, UserProfile reporterProfile) {
        return new AdminReportResponse(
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
