package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.CommentLikeCount;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.domain.FeedComment;
import com.fitset.user.domain.UserProfile;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedDetailResponse(
        UUID id,
        UserSummaryResponse author,
        String title,
        String content,
        FeedVisibility visibility,
        Instant startedAt,
        int activeDuration,
        int exerciseCount,
        int setCount,
        boolean hideWeight,
        BigDecimal totalVolume,
        BigDecimal maxWeight,
        List<FeedMuscleResponse> primaryMuscles,
        List<FeedMuscleResponse> secondaryMuscles,
        long likeCount,
        boolean likedByMe,
        List<InnerCommentResponse> comments,
        Instant createdAt
) {

    public static FeedDetailResponse of(
            UUID viewerId,
            Feed feed,
            Workout workout,
            List<ExerciseMuscle> exerciseMuscles,
            List<Muscle> muscles,
            List<FeedComment> comments,
            List<UserProfile> participants,
            long likeCount,
            boolean likedByMe,
            List<CommentLikeCount> commentLikeCounts,
            List<UUID> likedCommentIds
    ) {
        Map<UUID, UserProfile> profileByUserId = participants.stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByCommentId = commentLikeCounts.stream()
                .collect(toMap(CommentLikeCount::commentId, CommentLikeCount::count));
        Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);

        return new FeedDetailResponse(
                feed.getId(),
                UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getVisibility(),
                workout.getStartedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                feed.isHideWeight(),
                feed.isWeightHiddenFrom(viewerId) ? null : workout.totalVolume(),
                feed.isWeightHiddenFrom(viewerId) ? null : workout.maxWeight(),
                FeedMuscleResponse.ofAll(workout.primaryMuscles(exerciseMuscles, muscles)),
                FeedMuscleResponse.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles)),
                likeCount,
                likedByMe,
                comments.stream()
                        .map(comment -> InnerCommentResponse.of(
                                comment,
                                profileByUserId.get(comment.getUserId()),
                                likeCountByCommentId.getOrDefault(comment.getId(), 0L),
                                likedCommentIdSet.contains(comment.getId())))
                        .toList(),
                feed.getCreatedAt());
    }

    public record InnerCommentResponse(
            UUID id,
            UserSummaryResponse author,
            String content,
            long likeCount,
            boolean likedByMe,
            Instant createdAt
    ) {

        static InnerCommentResponse of(FeedComment comment, UserProfile author, long likeCount, boolean likedByMe) {
            return new InnerCommentResponse(
                    comment.getId(),
                    UserSummaryResponse.of(author),
                    comment.getContent(),
                    likeCount,
                    likedByMe,
                    comment.getCreatedAt());
        }
    }
}
