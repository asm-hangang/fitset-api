package com.fitset.api.dto;

import com.fitset.domain.report.Report;
import com.fitset.domain.report.ReportReason;
import com.fitset.domain.report.ReportTargetType;
import com.fitset.domain.user.profile.UserProfile;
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
        return new Report(reporterId, targetType, targetId, targetUser.getUserId(), targetUser.getNickname().getValue(),
                title, content, reason, detail);
    }
}
