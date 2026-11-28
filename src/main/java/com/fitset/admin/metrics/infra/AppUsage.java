package com.fitset.global.infra.analytics;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AppUsage(
        List<Daily> daily,
        Total current,
        Total previous,
        List<Event> events,
        List<Screen> screens,
        List<Version> versions,
        List<Source> sources,
        List<DailyCrash> crashes,
        List<CrashIssue> crashIssues) {

    public record Daily(
            LocalDate date,
            long activeUsers,
            long newUsers,
            long sessions,
            long removedUsers,
            long engagementSeconds) {}

    public record Total(long activeUsers, long newUsers, long sessions, long removedUsers, long engagementSeconds) {

        public static final Total EMPTY = new Total(0, 0, 0, 0, 0);
    }

    public record Event(String name, long eventCount, long userCount) {}

    public record Screen(String name, long viewCount, long userCount) {}

    public record Version(String platform, String version, long userCount) {}

    public record Source(String source, String medium, long userCount) {}

    public record DailyCrash(LocalDate date, long fatalCount, long nonFatalCount, long userCount) {}

    public record CrashIssue(
            String issueId,
            String title,
            @Nullable String subtitle,
            boolean fatal,
            long eventCount,
            long userCount,
            @Nullable String latestVersion,
            Instant lastSeenAt) {}
}
