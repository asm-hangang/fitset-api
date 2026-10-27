package com.fitset.report.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset._common.dto.PageQuery;
import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.repository.ReportRepository;
import com.fitset.report.usecase.output.ReportOutput;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Map;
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
            List<ReportOutput> items,
            boolean hasNext
    ) {

        static Output of(Slice<Report> reports, List<UserProfile> reporterProfiles) {
            Map<UUID, UserProfile> profileByUserId =
                    reporterProfiles.stream().collect(toMap(UserProfile::getUserId, identity()));

            return new Output(
                    reports.getContent().stream()
                            .map(report -> ReportOutput.of(report, profileByUserId.get(report.getReporterId())))
                            .toList(),
                    reports.hasNext());
        }
    }

    public Output execute(Input input) {
        Slice<Report> reports = reportRepository.findPageByStatus(
                input.status(), PageQuery.of(input.page(), input.limit()).toPageRequest());

        return Output.of(
                reports,
                userProfileRepository.findAllByUserIdIn(
                        reports.getContent().stream().map(Report::getReporterId).toList()));
    }
}
