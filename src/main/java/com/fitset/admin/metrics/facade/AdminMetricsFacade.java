package com.fitset.admin.metrics.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.metrics.domain.SocialMetricsSnapshot;
import com.fitset.admin.metrics.domain.UserMetricsSnapshot;
import com.fitset.admin.metrics.domain.WorkoutMetricsSnapshot;
import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.admin.metrics.service.AdminMetricsService;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.infra.media.MediaProperties;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminMetricsFacade {

    private final AdminMetricsService adminMetricsService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;
    private final FeedService feedService;
    private final CommentService commentService;
    private final WorkoutService workoutService;
    private final MediaProperties mediaProperties;

    @Transactional(readOnly = true)
    public WorkoutMetricsResponse getWorkoutMetrics(int days) {
        WorkoutMetricsSnapshot stats = adminMetricsService.getWorkoutStats(days);

        List<UUID> exerciseIds = stats.exerciseStats().exerciseIds();
        List<Exercise> exercises = exerciseService.getExercisesByIds(exerciseIds);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByIds(exerciseMuscles.muscleIds());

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
        UserMetricsSnapshot stats = adminMetricsService.getUserStats(days);
        List<UserProfile> topUserProfiles = profileService.getProfilesByUserIds(stats.topUserIds());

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
        SocialMetricsSnapshot stats = adminMetricsService.getSocialStats(days);

        List<UUID> topFeedIds = stats.topFeedIds();
        List<Feed> topFeeds = feedService.getFeedsByIds(topFeedIds);
        FeedCounts commentCounts = commentService.countByFeedIds(topFeedIds);

        List<Workout> workouts = workoutService.getWorkoutsByIds(workoutIdsOf(topFeeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);
        List<UserProfile> authors = profileService.getProfilesByUserIds(authorIdsOf(topFeeds));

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
