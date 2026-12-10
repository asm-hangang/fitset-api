package com.fitset.admin.metrics.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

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
import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.infra.media.MediaProperties;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final MediaProperties mediaProperties;

    @Transactional(readOnly = true)
    public WorkoutMetricsResponse getWorkoutMetrics(int days) {
        WorkoutMetricsSnapshot stats = readWorkoutStats(days);
        List<UUID> exerciseIds = stats.exerciseStats().exerciseIds();
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIds);
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(exerciseMuscles.muscleIds());

        return WorkoutMetricsResponse.of(
                stats.period(),
                stats.total(),
                stats.exerciseStats(),
                stats.previousTotal(),
                stats.previousExerciseStats(),
                stats.dailyWorkouts(),
                stats.dailySets(),
                stats.timeSlots(),
                stats.durations(),
                exercises,
                exerciseMuscles,
                muscles,
                mediaProperties);
    }

    @Transactional(readOnly = true)
    public UserMetricsResponse getUserMetrics(int days) {
        UserMetricsSnapshot stats = readUserStats(days);
        List<UserProfile> topUserProfiles = userProfileRepository.findAllByUserIdIn(stats.topUserIds());

        return UserMetricsResponse.of(
                stats.period(),
                stats.dailySignups(),
                stats.dailyWorkouts(),
                stats.activeUserCount(),
                stats.previousActiveUserCount(),
                stats.dailyActiveUserCount(),
                stats.weeklyActiveUserCount(),
                stats.monthlyActiveUserCount(),
                stats.funnel(),
                stats.providers(),
                stats.profileSegments(),
                stats.topUsers(),
                topUserProfiles);
    }

    @Transactional(readOnly = true)
    public SocialMetricsResponse getSocialMetrics(int days) {
        SocialMetricsSnapshot stats = readSocialStats(days);
        List<UUID> topFeedIds = stats.topFeedIds();
        List<Feed> topFeeds = feedRepository.findAllByIdIn(topFeedIds);
        FeedCounts commentCounts = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(topFeedIds));
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(topFeeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIdsOf(topFeeds));

        return SocialMetricsResponse.of(
                stats.period(),
                stats.feeds(),
                stats.comments(),
                stats.likes(),
                stats.follows(),
                stats.visibilities(),
                stats.mostLikedFeeds(),
                topFeeds,
                workouts,
                exerciseMuscles,
                muscles,
                authors,
                commentCounts);
    }

    private WorkoutMetricsSnapshot readWorkoutStats(int days) {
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

    private UserMetricsSnapshot readUserStats(int days) {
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

    private SocialMetricsSnapshot readSocialStats(int days) {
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

    private static List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private static Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private static List<UUID> authorIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getUserId).toList();
    }
}
