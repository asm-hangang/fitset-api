package com.fitset.api.social.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedCount;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedSummaryOutput(
        UUID id,
        UUID workoutId,
        UserSummaryOutput author,
        String title,
        String content,
        FeedVisibility visibility,
        Instant startedAt,
        int activeDuration,
        int exerciseCount,
        int setCount,
        boolean hideWeight,
        boolean hideHeartRate,
        BigDecimal totalVolume,
        BigDecimal maxWeight,
        List<FeedMuscleOutput> primaryMuscles,
        List<FeedMuscleOutput> secondaryMuscles,
        long likeCount,
        boolean likedByMe,
        long commentCount,
        Instant createdAt
) {

    public static List<FeedSummaryOutput> ofAll(
            UUID viewerId,
            List<Feed> feeds,
            List<Workout> workouts,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            List<FeedCount> likeCounts,
            List<FeedCount> commentCounts,
            List<UUID> likedFeedIds
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByFeedId = likeCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));
        Map<UUID, Long> commentCountByFeedId = commentCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return feeds.stream()
                .map(feed -> of(
                        viewerId,
                        feed,
                        workoutById.get(feed.getWorkoutId()),
                        exerciseMuscles,
                        muscles,
                        profileByUserId.get(feed.getUserId()),
                        likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                        likedFeedIdSet.contains(feed.getId()),
                        commentCountByFeedId.getOrDefault(feed.getId(), 0L)))
                .toList();
    }

    private static FeedSummaryOutput of(
            UUID viewerId,
            Feed feed,
            Workout workout,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            UserProfile author,
            long likeCount,
            boolean likedByMe,
            long commentCount
    ) {
        Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

        return new FeedSummaryOutput(
                feed.getId(),
                feed.getWorkoutId(),
                UserSummaryOutput.of(author),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getVisibility(),
                workout.getStartedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                feed.isHideWeight(),
                feed.isHideHeartRate(),
                feed.isWeightHiddenFrom(viewerId) ? null : workout.getTotalVolume(),
                feed.isWeightHiddenFrom(viewerId) ? null : workout.maxWeight(),
                FeedMuscleOutput.ofAll(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                FeedMuscleOutput.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                likeCount,
                likedByMe,
                commentCount,
                feed.getCreatedAt());
    }
}
