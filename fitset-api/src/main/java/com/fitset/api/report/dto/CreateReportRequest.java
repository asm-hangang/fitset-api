package com.fitset.api.report.dto;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.user.profile.UserProfile;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateReportRequest(
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Nullable String detail
) {

    public Report toReport(UUID reporterId, UserProfile targetUser, @Nullable String title, @Nullable String content) {
        return new Report(reporterId, targetType, targetId, targetUser.getUserId(), targetUser.getNickname(),
                title, content, reason, detail);
    }
}
