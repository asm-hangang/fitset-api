package com.fitset.admin.report.usecase;

import com.fitset.admin.report.usecase.mapper.AdminGetReportsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetReportsUseCase {

    private final ReportRepository reportRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            @Nullable ReportStatus status,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<Report> items,
            boolean hasNext
    ) {

        public record Report(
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
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Report> reports = reportRepository.findPageByStatus(input.status(), pageRequest);

        List<UUID> reporterIds = reporterIdsOf(reports);
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(reporterIds);

        return AdminGetReportsMapper.toOutput(reports, reporterProfiles);
    }

    private List<UUID> reporterIdsOf(Slice<Report> reports) {
        return reports.getContent().stream().map(Report::getReporterId).toList();
    }
}
