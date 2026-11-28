package com.fitset.admin.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.domain.AdminAccount;
import com.fitset.domain.report.Report;
import com.fitset.domain.report.ReportReason;
import com.fitset.domain.report.ReportStatus;
import com.fitset.domain.report.ReportTargetType;
import com.fitset.domain.user.profile.UserProfile;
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
            Instant createdAt,
            @Nullable Instant handledAt,
            @Nullable String handlerName,
            @Nullable String handleMemo
    ) {
    }

    public static ReportListResponse of(
            Slice<Report> reports,
            List<UserProfile> reporterProfiles,
            List<AdminAccount> handlers
    ) {
        Map<UUID, UserProfile> profileByUserId =
                reporterProfiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, String> handlerNameById = handlers.stream().collect(toMap(AdminAccount::getId, AdminAccount::getName));

        return new ReportListResponse(
                reports.getContent().stream()
                        .map(report -> toReport(
                                report,
                                nicknameOf(profileByUserId, report.getReporterId()),
                                handlerNameOf(handlerNameById, report.getHandledBy())))
                        .toList(),
                reports.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> profileByUserId, UUID userId) {
        return Optional.ofNullable(profileByUserId.get(userId)).map(profile -> profile.getNickname().getValue()).orElse(null);
    }

    private static @Nullable String handlerNameOf(Map<UUID, String> handlerNameById, @Nullable UUID handledBy) {
        return handledBy == null ? null : handlerNameById.get(handledBy);
    }

    private static ReportResponse toReport(
            Report report,
            @Nullable String reporterNickname,
            @Nullable String handlerName
    ) {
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
                report.getCreatedAt(),
                report.getHandledAt(),
                handlerName,
                report.getHandleMemo());
    }
}
