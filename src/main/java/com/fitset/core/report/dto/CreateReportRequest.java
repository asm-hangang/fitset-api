package com.fitset.core.report.dto;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.user.domain.UserProfile;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateReportRequest(
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Nullable String detail) {

    public Report toReport(UUID reporterId, UserProfile targetUser, @Nullable String title, @Nullable String content) {
        return new Report(
                reporterId,
                targetType,
                targetId,
                targetUser.getUserId(),
                targetUser.getNickname().getValue(),
                title,
                content,
                reason,
                detail);
    }
}
