package com.fitset.admin.metrics.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.global.infra.analytics.AppUsage;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public record AppMetricsResponse(
        LocalDate startDate,
        LocalDate endDate,
        @Nullable LocalDate latestDataDate,
        SummaryResponse current,
        SummaryResponse previous,
        List<DailyResponse> daily,
        List<EventResponse> events,
        List<ScreenResponse> screens,
        List<VersionResponse> versions,
        List<SourceResponse> sources,
        List<CrashResponse> crashes,
        List<CrashIssueResponse> crashIssues) {

    public record SummaryResponse(
            long activeUserCount,
            long newUserCount,
            long sessionCount,
            long removedUserCount,
            long engagementSeconds) {}

    public record DailyResponse(
            LocalDate date,
            long activeUserCount,
            long newUserCount,
            long sessionCount,
            long removedUserCount,
            long engagementSeconds) {}

    public record EventResponse(String name, long eventCount, long userCount) {}

    public record ScreenResponse(String name, long viewCount, long userCount) {}

    public record VersionResponse(String platform, String version, long userCount) {}

    public record SourceResponse(String source, String medium, long userCount) {}

    public record CrashResponse(LocalDate date, long fatalCount, long nonFatalCount, long userCount) {}

    public record CrashIssueResponse(
            String issueId,
            String title,
            @Nullable String subtitle,
            boolean fatal,
            long eventCount,
            long userCount,
            @Nullable String latestVersion,
            Instant lastSeenAt) {}

    public static AppMetricsResponse of(MetricsPeriod period, AppUsage usage) {
        Map<LocalDate, AppUsage.Daily> dailyByDate =
                usage.daily().stream().collect(toMap(AppUsage.Daily::date, identity()));
        Map<LocalDate, AppUsage.DailyCrash> crashByDate =
                usage.crashes().stream().collect(toMap(AppUsage.DailyCrash::date, identity()));

        return new AppMetricsResponse(
                period.startDate(),
                period.endDate(),
                usage.daily().stream()
                        .filter(daily -> daily.activeUsers() > 0)
                        .map(AppUsage.Daily::date)
                        .max(Comparator.naturalOrder())
                        .orElse(null),
                toSummary(usage.current()),
                toSummary(usage.previous()),
                period.dates().stream()
                        .map(date -> toDaily(date, dailyByDate.get(date)))
                        .toList(),
                usage.events().stream()
                        .map(event -> new EventResponse(event.name(), event.eventCount(), event.userCount()))
                        .toList(),
                usage.screens().stream()
                        .map(screen -> new ScreenResponse(screen.name(), screen.viewCount(), screen.userCount()))
                        .toList(),
                usage.versions().stream()
                        .map(version -> new VersionResponse(version.platform(), version.version(), version.userCount()))
                        .toList(),
                usage.sources().stream()
                        .map(source -> new SourceResponse(source.source(), source.medium(), source.userCount()))
                        .toList(),
                period.dates().stream()
                        .map(date -> Optional.ofNullable(crashByDate.get(date))
                                .map(crash -> new CrashResponse(
                                        date, crash.fatalCount(), crash.nonFatalCount(), crash.userCount()))
                                .orElse(new CrashResponse(date, 0, 0, 0)))
                        .toList(),
                usage.crashIssues().stream()
                        .map(issue -> new CrashIssueResponse(
                                issue.issueId(),
                                issue.title(),
                                issue.subtitle(),
                                issue.fatal(),
                                issue.eventCount(),
                                issue.userCount(),
                                issue.latestVersion(),
                                issue.lastSeenAt()))
                        .toList());
    }

    private static SummaryResponse toSummary(AppUsage.Total total) {
        return new SummaryResponse(
                total.activeUsers(),
                total.newUsers(),
                total.sessions(),
                total.removedUsers(),
                total.engagementSeconds());
    }

    private static DailyResponse toDaily(LocalDate date, AppUsage.@Nullable Daily daily) {
        if (daily == null) {
            return new DailyResponse(date, 0, 0, 0, 0, 0);
        }
        return new DailyResponse(
                date,
                daily.activeUsers(),
                daily.newUsers(),
                daily.sessions(),
                daily.removedUsers(),
                daily.engagementSeconds());
    }
}
