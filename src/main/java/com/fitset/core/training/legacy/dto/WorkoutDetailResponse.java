package com.fitset.core.training.legacy.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.dto.WorkoutDetailV2Response.ExerciseResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response.HeartRateResponse;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutMuscleAnalysis;
import com.fitset.core.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutDetailResponse(
        UUID id,
        @Nullable UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        @Nullable Integer calories,
        List<ExerciseResponse> exercises,
        @Nullable HeartRateResponse heartRate,
        @Nullable FeedResponse feed) {

    public record FeedResponse(
            UUID id,
            AuthorResponse author,
            String title,
            @Nullable String content,
            FeedVisibility visibility,
            boolean hideWeight,
            boolean hideHeartRate,
            List<MuscleResponse> primaryMuscles,
            List<MuscleResponse> secondaryMuscles,
            long likeCount,
            boolean likedByMe,
            List<CommentResponse> comments,
            Instant createdAt) {

        public static FeedResponse of(
                Feed feed,
                Workout workout,
                ExerciseMuscles exerciseMuscles,
                List<MuscleCategory> muscles,
                List<FeedComment> comments,
                List<UserProfile> participants,
                long likeCount,
                boolean likedByMe,
                CommentLikeCounts commentLikeCounts,
                List<UUID> likedCommentIds) {
            Map<UUID, UserProfile> profileByUserId =
                    participants.stream().collect(toMap(UserProfile::getUserId, identity()));
            Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);
            WorkoutMuscleAnalysis analysis = new WorkoutMuscleAnalysis(workout, exerciseMuscles, muscles);
            Map<UUID, Integer> activations = analysis.activations();
            UserProfile author = requireNonNull(profileByUserId.get(feed.getUserId()));

            return new FeedResponse(
                    feed.getId(),
                    AuthorResponse.from(author),
                    feed.getTitle(),
                    feed.getContent(),
                    feed.getSharing().getVisibility(),
                    feed.getSharing().isHideWeight(),
                    feed.getSharing().isHideHeartRate(),
                    toMuscles(analysis.primaryMuscles(), activations),
                    toMuscles(analysis.secondaryMuscles(), activations),
                    likeCount,
                    likedByMe,
                    comments.stream()
                            .map(comment -> toComment(
                                    comment,
                                    requireNonNull(profileByUserId.get(comment.getUserId())),
                                    commentLikeCounts.countOf(comment.getId()),
                                    likedCommentIdSet.contains(comment.getId())))
                            .toList(),
                    feed.getCreatedAt());
        }

        private static List<MuscleResponse> toMuscles(
                List<MuscleCategory> muscles, Map<UUID, Integer> activationByMuscleId) {
            return muscles.stream()
                    .map(muscle -> new MuscleResponse(
                            muscle.getId(), muscle.getName(), requireNonNull(activationByMuscleId.get(muscle.getId()))))
                    .toList();
        }

        private static CommentResponse toComment(
                FeedComment comment, UserProfile commenter, long likeCount, boolean likedByMe) {
            return new CommentResponse(
                    comment.getId(),
                    AuthorResponse.from(commenter),
                    comment.getContent(),
                    likeCount,
                    likedByMe,
                    comment.getCreatedAt());
        }
    }

    public record AuthorResponse(UUID userId, String nickname, String profileImageUrl) {

        public static AuthorResponse from(UserProfile profile) {
            return new AuthorResponse(
                    profile.getUserId(),
                    profile.getNickname().getValue(),
                    profile.getProfileImageUrl().getValue());
        }
    }

    public record MuscleResponse(UUID muscleId, String name, int activation) {}

    public record CommentResponse(
            UUID id, AuthorResponse author, String content, long likeCount, boolean likedByMe, Instant createdAt) {}

    public static WorkoutDetailResponse of(WorkoutDetailV2Response detail, @Nullable FeedResponse feed) {
        return new WorkoutDetailResponse(
                detail.id(),
                detail.routineId(),
                detail.startedAt(),
                detail.endedAt(),
                detail.pause(),
                detail.activeDuration(),
                detail.calories(),
                detail.exercises(),
                detail.heartRate(),
                feed);
    }
}
