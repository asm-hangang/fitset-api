package com.fitset.api.social.feed.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedListResponse(
        List<FeedResponse> items,
        boolean hasNext
) {

    public record FeedResponse(
            UUID id,
            UUID workoutId,
            AuthorResponse author,
            String title,
            @Nullable String content,
            FeedVisibility visibility,
            Instant startedAt,
            int activeDuration,
            int exerciseCount,
            int setCount,
            boolean hideWeight,
            boolean hideHeartRate,
            @Nullable BigDecimal totalVolume,
            @Nullable BigDecimal maxWeight,
            List<MuscleResponse> primaryMuscles,
            List<MuscleResponse> secondaryMuscles,
            long likeCount,
            boolean likedByMe,
            long commentCount,
            Instant createdAt
    ) {
    }

    public record AuthorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static AuthorResponse from(UserProfile profile) {
            return new AuthorResponse(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
        }
    }

    public record MuscleResponse(
            UUID muscleId,
            String name,
            int activation
    ) {
    }

    public static FeedListResponse of(
            UUID viewerId,
            List<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            FeedCounts likeCounts,
            FeedCounts commentCounts,
            List<UUID> likedFeedIds,
            boolean hasNext
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return new FeedListResponse(feeds.stream()
                .map(feed -> toFeed(
                        viewerId,
                        feed,
                        requireNonNull(workoutById.get(feed.getWorkoutId())),
                        requireNonNull(profileByUserId.get(feed.getUserId())),
                        exerciseMuscles,
                        muscles,
                        likeCounts.countOf(feed.getId()),
                        likedFeedIdSet.contains(feed.getId()),
                        commentCounts.countOf(feed.getId())))
                .toList(),
                hasNext);
    }

    private static FeedResponse toFeed(
            UUID viewerId,
            Feed feed,
            Workout workout,
            UserProfile author,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            long likeCount,
            boolean likedByMe,
            long commentCount
    ) {
        Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);
        boolean weightHidden = feed.isWeightHiddenFrom(viewerId);

        return new FeedResponse(
                feed.getId(),
                feed.getWorkoutId(),
                AuthorResponse.from(author),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getSharing().getVisibility(),
                workout.getStartedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                feed.getSharing().isHideWeight(),
                feed.getSharing().isHideHeartRate(),
                weightHidden ? null : workout.getTotalVolume(),
                weightHidden ? null : workout.maxWeight(),
                toMuscles(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                toMuscles(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                likeCount,
                likedByMe,
                commentCount,
                feed.getCreatedAt());
    }

    private static List<MuscleResponse> toMuscles(
            List<MuscleCategory> muscles,
            Map<UUID, Integer> activationByMuscleId
    ) {
        return muscles.stream()
                .map(muscle -> new MuscleResponse(
                        muscle.getId(),
                        muscle.getName(),
                        requireNonNull(activationByMuscleId.get(muscle.getId()))))
                .toList();
    }
}
