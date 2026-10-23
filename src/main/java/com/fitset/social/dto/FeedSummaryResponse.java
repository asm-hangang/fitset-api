package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.domain.FeedCount;
import com.fitset.user.domain.UserProfile;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedSummaryResponse(
        UUID id,
        UUID workoutId,
        UserSummaryResponse author,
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
        List<FeedMuscleResponse> primaryMuscles,
        List<FeedMuscleResponse> secondaryMuscles,
        long likeCount,
        boolean likedByMe,
        long commentCount,
        Instant createdAt
) {

    public static List<FeedSummaryResponse> ofAll(
            UUID viewerId,
            List<Feed> feeds,
            List<Workout> workouts,
            List<ExerciseMuscle> exerciseMuscles,
            List<Muscle> muscles,
            List<UserProfile> authors,
            List<FeedCount> likeCounts,
            List<FeedCount> commentCounts,
            List<UUID> likedFeedIds
    ) {
        Map<UUID, Workout> workoutById = workouts.stream()
                .collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = authors.stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByFeedId = likeCounts.stream()
                .collect(toMap(FeedCount::feedId, FeedCount::count));
        Map<UUID, Long> commentCountByFeedId = commentCounts.stream()
                .collect(toMap(FeedCount::feedId, FeedCount::count));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return feeds.stream()
                .map(feed -> {
                    Workout workout = workoutById.get(feed.getWorkoutId());
                    Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

                    return new FeedSummaryResponse(
                            feed.getId(),
                            feed.getWorkoutId(),
                            UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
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
                            FeedMuscleResponse.ofAll(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                            FeedMuscleResponse.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                            likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                            likedFeedIdSet.contains(feed.getId()),
                            commentCountByFeedId.getOrDefault(feed.getId(), 0L),
                            feed.getCreatedAt());
                })
                .toList();
    }
}
