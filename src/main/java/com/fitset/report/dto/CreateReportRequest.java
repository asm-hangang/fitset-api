package com.fitset.report.dto;

import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportReason;
import com.fitset.report.domain.ReportTargetType;
import com.fitset.user.domain.UserProfile;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateReportRequest(
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Size(max = 500) String detail
) {

    public Report toReport(UUID reporterId, UserProfile targetUser, String targetTitle, String targetContent) {
        return new Report(
                reporterId,
                targetType,
                targetId,
                targetUser.getUserId(),
                targetUser.getNickname(),
                targetTitle,
                targetContent,
                reason,
                detail);
    }
}
