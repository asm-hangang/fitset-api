package com.fitset.admin.report.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.report.usecase.AdminGetReportsUseCase.Output;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class AdminGetReportsMapper {

    private AdminGetReportsMapper() {
    }

    public static Output toOutput(Slice<Report> reports, List<UserProfile> reporterProfiles) {
        Map<UUID, UserProfile> profileByUserId =
                reporterProfiles.stream().collect(toMap(UserProfile::getUserId, identity()));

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
