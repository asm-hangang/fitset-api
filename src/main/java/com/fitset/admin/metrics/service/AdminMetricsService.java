package com.fitset.admin.metrics.service;

import com.fitset.admin.metrics.domain.DailyCounts;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.ExerciseStats;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.domain.ProfileSegments;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.SignupFunnel;
import com.fitset.admin.metrics.domain.SocialMetricsSnapshot;
import com.fitset.admin.metrics.domain.UserMetricsSnapshot;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.admin.metrics.domain.VisibilityCount;
import com.fitset.admin.metrics.domain.WorkoutDurationCount;
import com.fitset.admin.metrics.domain.WorkoutMetricsSnapshot;
import com.fitset.admin.metrics.domain.WorkoutTimeSlot;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import com.fitset.core.social.domain.FeedCount;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminMetricsService {

    private static final int TOP_USERS = 10;
    private static final int TOP_FEEDS = 5;
    private static final int WEEK_DAYS = 7;
    private static final int MONTH_DAYS = 30;

    private final AdminStatsRepository adminStatsRepository;

    @Transactional(readOnly = true)
    public WorkoutMetricsSnapshot getWorkoutStats(int days) {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now(), days);
        Instant since = period.startInclusive();
        Instant until = period.endExclusive();
        MetricsPeriod previous = period.previous();

        WorkoutTotal total = adminStatsRepository.findWorkoutTotalBetween(since, until);
        WorkoutTotal previousTotal = adminStatsRepository.findWorkoutTotalBetween(previous.startInclusive(), since);
        ExerciseStats exerciseStats = new ExerciseStats(adminStatsRepository.findExerciseStatsBetween(since, until));
        ExerciseStats previousExerciseStats =
                new ExerciseStats(adminStatsRepository.findExerciseStatsBetween(previous.startInclusive(), since));
        List<DailyWorkout> dailyWorkouts = adminStatsRepository.findDailyWorkoutsSince(since);
        DailyCounts dailySets = DailyCounts.of(adminStatsRepository.findDailySetsBetween(since, until));
        List<WorkoutTimeSlot> timeSlots = adminStatsRepository.findWorkoutTimeSlotsBetween(since, until);
        List<WorkoutDurationCount> durations = adminStatsRepository.findWorkoutDurationsBetween(since, until);

        return new WorkoutMetricsSnapshot(
                period,
                total,
                previousTotal,
                exerciseStats,
                previousExerciseStats,
                dailyWorkouts,
                dailySets,
                timeSlots,
                durations);
    }

    @Transactional(readOnly = true)
    public UserMetricsSnapshot getUserStats(int days) {
        Instant now = Instant.now();
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(now, days);
        Instant since = period.startInclusive();
        Instant until = period.endExclusive();
        MetricsPeriod previous = period.previous();
        MetricsPeriod today = MetricsPeriod.recentDaysUntil(now, 1);
        MetricsPeriod week = MetricsPeriod.recentDaysUntil(now, WEEK_DAYS);
        MetricsPeriod month = MetricsPeriod.recentDaysUntil(now, MONTH_DAYS);

        DailyCounts dailySignups =
                DailyCounts.of(adminStatsRepository.findDailySignupsSince(previous.startInclusive()));
        List<DailyWorkout> dailyWorkouts = adminStatsRepository.findDailyWorkoutsSince(since);
        long activeUserCount = adminStatsRepository.countActiveUsersBetween(since, until);
        long previousActiveUserCount = adminStatsRepository.countActiveUsersBetween(previous.startInclusive(), since);
        long dailyActiveUserCount = adminStatsRepository.countActiveUsersBetween(today.startInclusive(), until);
        long weeklyActiveUserCount = adminStatsRepository.countActiveUsersBetween(week.startInclusive(), until);
        long monthlyActiveUserCount = adminStatsRepository.countActiveUsersBetween(month.startInclusive(), until);
        SignupFunnel funnel = new SignupFunnel(
                adminStatsRepository.countSignupsBetween(since, until),
                adminStatsRepository.countProfilesSignedUpBetween(since, until),
                adminStatsRepository.countWorkoutUsersSignedUpBetween(since, until));
        List<ProviderCount> providers = adminStatsRepository.findProviderCounts();
        ProfileSegments profileSegments = new ProfileSegments(adminStatsRepository.findProfileSegments());
        List<UserWorkoutStat> topUsers =
                adminStatsRepository.findTopWorkoutUsersBetween(since, until, Limit.of(TOP_USERS));

        return new UserMetricsSnapshot(
                period,
                dailySignups,
                dailyWorkouts,
                activeUserCount,
                previousActiveUserCount,
                dailyActiveUserCount,
                weeklyActiveUserCount,
                monthlyActiveUserCount,
                funnel,
                providers,
                profileSegments,
                topUsers);
    }

    @Transactional(readOnly = true)
    public SocialMetricsSnapshot getSocialStats(int days) {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now(), days);
        Instant since = period.startInclusive();
        Instant until = period.endExclusive();
        Instant previousSince = period.previous().startInclusive();

        DailyCounts feeds = DailyCounts.of(adminStatsRepository.findDailyFeedsBetween(previousSince, until));
        DailyCounts comments = DailyCounts.of(adminStatsRepository.findDailyCommentsBetween(previousSince, until));
        DailyCounts likes = DailyCounts.of(adminStatsRepository.findDailyLikesBetween(previousSince, until));
        DailyCounts follows = DailyCounts.of(adminStatsRepository.findDailyFollowsBetween(previousSince, until));
        List<VisibilityCount> visibilities = adminStatsRepository.findFeedVisibilitiesBetween(since, until);
        List<FeedCount> mostLikedFeeds =
                adminStatsRepository.findMostLikedFeedsBetween(since, until, Limit.of(TOP_FEEDS));

        return new SocialMetricsSnapshot(period, feeds, comments, likes, follows, visibilities, mostLikedFeeds);
    }
}
