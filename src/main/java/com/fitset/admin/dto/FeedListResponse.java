package com.fitset.admin.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedCounts;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.user.profile.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record FeedListResponse(
        List<FeedResponse> items,
        boolean hasNext
) {

    public record FeedResponse(
            UUID id,
            UUID userId,
            @Nullable String nickname,
            String title,
            @Nullable String content,
            FeedVisibility visibility,
            long likeCount,
            long commentCount,
            Instant createdAt,
            int activeDuration,
            int exerciseCount,
            int setCount,
            BigDecimal totalVolume
    ) {
    }

    public static FeedListResponse of(
            Slice<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            FeedCounts likeCounts,
            FeedCounts commentCounts
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new FeedListResponse(
                feeds.getContent().stream()
                        .map(feed -> toFeed(
                                feed,
                                nicknameOf(authorByUserId, feed.getUserId()),
                                requireNonNull(workoutById.get(feed.getWorkoutId())),
                                exerciseMuscles,
                                muscles,
                                likeCounts.countOf(feed.getId()),
                                commentCounts.countOf(feed.getId())))
                        .toList(),
                feeds.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> authorByUserId, UUID userId) {
        return Optional.ofNullable(authorByUserId.get(userId)).map(profile -> profile.getNickname().getValue()).orElse(null);
    }

    private static FeedResponse toFeed(
            Feed feed,
            @Nullable String nickname,
            Workout workout,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            long likeCount,
            long commentCount
    ) {
        return new FeedResponse(
                feed.getId(),
                feed.getUserId(),
                nickname,
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getSharing().getVisibility(),
                likeCount,
                commentCount,
                feed.getCreatedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                workout.getTotalVolume());
    }
}
