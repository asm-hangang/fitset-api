package com.fitset.admin.report.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.user.profile.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record ReportListResponse(
        List<ReportResponse> items,
        boolean hasNext
) {

    public record ReportResponse(
            UUID id,
            UUID reporterId,
            @Nullable String reporterNickname,
            ReportTargetType targetType,
            UUID targetId,
            UUID targetUserId,
            String targetNickname,
            @Nullable String targetTitle,
            @Nullable String targetContent,
            ReportReason reason,
            @Nullable String detail,
            ReportStatus status,
            Instant createdAt
    ) {
    }

    public static ReportListResponse of(Slice<Report> reports, List<UserProfile> reporterProfiles) {
        Map<UUID, UserProfile> profileByUserId =
                reporterProfiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new ReportListResponse(
                reports.getContent().stream()
                        .map(report -> toReport(report, nicknameOf(profileByUserId, report.getReporterId())))
                        .toList(),
                reports.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> profileByUserId, UUID userId) {
        return Optional.ofNullable(profileByUserId.get(userId)).map(UserProfile::getNickname).orElse(null);
    }

    private static ReportResponse toReport(Report report, @Nullable String reporterNickname) {
        return new ReportResponse(
                report.getId(),
                report.getReporterId(),
                reporterNickname,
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
