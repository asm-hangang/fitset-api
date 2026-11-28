package com.fitset.admin.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import com.fitset.core.user.domain.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedDetailResponse(
        UUID id,
        UUID userId,
        @Nullable String nickname,
        @Nullable String profileImageUrl,
        String title,
        @Nullable String content,
        FeedVisibility visibility,
        boolean hideWeight,
        long likeCount,
        long commentCount,
        Instant createdAt,
        WorkoutResponse workout,
        List<CommentResponse> comments
) {

    public record WorkoutResponse(
            UUID id,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            BigDecimal totalVolume,
            int setCount,
            List<ExerciseResponse> exercises
    ) {

        public record ExerciseResponse(
                UUID exerciseId,
                @Nullable String name,
                List<SetResponse> sets
        ) {
        }

        public record SetResponse(
                @Nullable BigDecimal weight,
                @Nullable Integer reps,
                @Nullable Integer duration
        ) {
        }
    }

    public record CommentResponse(
            UUID id,
            UUID userId,
            @Nullable String nickname,
            @Nullable String profileImageUrl,
            String content,
            long likeCount,
            Instant createdAt
    ) {
    }

    public static FeedDetailResponse of(
            Feed feed,
            Workout workout,
            List<Exercise> exercises,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            long likeCount,
            List<FeedComment> comments,
            CommentLikeCounts commentLikeCounts,
            List<UserProfile> profiles
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Optional<UserProfile> author = Optional.ofNullable(profileByUserId.get(feed.getUserId()));

        return new FeedDetailResponse(
                feed.getId(),
                feed.getUserId(),
                author.map(profile -> profile.getNickname().getValue()).orElse(null),
                author.map(profile -> profile.getProfileImageUrl().getValue()).orElse(null),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getSharing().getVisibility(),
                feed.getSharing().isHideWeight(),
                likeCount,
                comments.size(),
                feed.getCreatedAt(),
                new WorkoutResponse(
                        workout.getId(),
                        workout.getStartedAt(),
                        workout.getEndedAt(),
                        workout.getActiveDuration(),
                        workout.getTotalVolume(),
                        workout.setCount(),
                        workout.getExercises().stream()
                                .map(exercise -> toExercise(exercise, exerciseById.get(exercise.getExerciseId())))
                                .toList()),
                comments.stream()
                        .map(comment -> toComment(comment, profileByUserId.get(comment.getUserId()), commentLikeCounts))
                        .toList());
    }

    private static WorkoutResponse.ExerciseResponse toExercise(WorkoutExercise exercise, @Nullable Exercise catalog) {
        return new WorkoutResponse.ExerciseResponse(
                exercise.getExerciseId(),
                catalog == null ? null : catalog.getName(),
                exercise.getSets().stream().map(FeedDetailResponse::toSet).toList());
    }

    private static WorkoutResponse.SetResponse toSet(WorkoutExerciseSet set) {
        return new WorkoutResponse.SetResponse(set.getWeight(), set.getReps(), set.getDuration());
    }

    private static CommentResponse toComment(
            FeedComment comment,
            @Nullable UserProfile profile,
            CommentLikeCounts commentLikeCounts
    ) {
        return new CommentResponse(
                comment.getId(),
                comment.getUserId(),
                profile == null ? null : profile.getNickname().getValue(),
                profile == null ? null : profile.getProfileImageUrl().getValue(),
                comment.getContent(),
                commentLikeCounts.countOf(comment.getId()),
                comment.getCreatedAt());
    }
}
