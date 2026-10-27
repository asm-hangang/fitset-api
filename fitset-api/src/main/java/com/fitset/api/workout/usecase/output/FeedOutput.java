package com.fitset.api.workout.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.usecase.output.FeedMuscleOutput;
import com.fitset.api.social.usecase.output.UserSummaryOutput;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.social.CommentLikeCount;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedOutput(
        UUID id,
        UserSummaryOutput author,
        String title,
        String content,
        FeedVisibility visibility,
        boolean hideWeight,
        boolean hideHeartRate,
        List<FeedMuscleOutput> primaryMuscles,
        List<FeedMuscleOutput> secondaryMuscles,
        long likeCount,
        boolean likedByMe,
        List<CommentOutput> comments,
        Instant createdAt
) {

    public static FeedOutput of(
            Feed feed,
            Workout workout,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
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
        Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

        return new FeedOutput(
                feed.getId(),
                UserSummaryOutput.of(profileByUserId.get(feed.getUserId())),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getVisibility(),
                feed.isHideWeight(),
                feed.isHideHeartRate(),
                FeedMuscleOutput.ofAll(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                FeedMuscleOutput.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                likeCount,
                likedByMe,
                comments.stream()
                        .map(comment -> new CommentOutput(
                                comment.getId(),
                                UserSummaryOutput.of(profileByUserId.get(comment.getUserId())),
                                comment.getContent(),
                                likeCountByCommentId.getOrDefault(comment.getId(), 0L),
                                likedCommentIdSet.contains(comment.getId()),
                                comment.getCreatedAt()))
                        .toList(),
                feed.getCreatedAt());
    }
}
