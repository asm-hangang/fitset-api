package com.fitset.admin.report.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetReportsUseCase {

    private final ReportRepository reportRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            ReportStatus status,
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
        }
    }

    public Output execute(Input input) {
        Slice<Report> reports = reportRepository.findPageByStatus(
                input.status(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(
                        reports.getContent().stream().map(Report::getReporterId).toList())
                .stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                reports.getContent().stream()
                        .map(report -> new Output.Report(
                                report.getId(),
                                report.getReporterId(),
                                Optional.ofNullable(profileByUserId.get(report.getReporterId()))
                                        .map(UserProfile::getNickname)
                                        .orElse(null),
                                report.getTargetType(),
                                report.getTargetId(),
                                report.getTargetUserId(),
                                report.getTargetNickname(),
                                report.getTargetTitle(),
                                report.getTargetContent(),
                                report.getReason(),
                                report.getDetail(),
                                report.getStatus(),
                                report.getCreatedAt()))
                        .toList(),
                reports.hasNext());
    }
}
