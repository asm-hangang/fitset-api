package com.fitset.api.dto;

import com.fitset.domain.social.feed.FeedAuthor;
import com.fitset.domain.social.feed.FeedCard;
import com.fitset.domain.social.feed.FeedVisibility;
import com.fitset.domain.social.feed.FeedWorkoutCard;
import com.fitset.domain.social.feed.reaction.FeedReactionCounts;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedDetailResponse(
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

    public record AuthorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static AuthorResponse from(FeedAuthor author) {
            return new AuthorResponse(author.userId(), author.nickname(), author.profileImageUrl());
        }
    }

    public record MuscleResponse(
            UUID muscleId,
            String name,
            int activation
    ) {

        public static MuscleResponse from(FeedWorkoutCard.Muscle muscle) {
            return new MuscleResponse(muscle.muscleId(), muscle.name(), muscle.activation());
        }
    }

    public static FeedDetailResponse of(
            UUID viewerId,
            FeedCard card,
            FeedAuthor author,
            FeedReactionCounts reactionCounts,
            boolean likedByMe
    ) {
        FeedWorkoutCard workout = card.workout();
        boolean weightHidden = card.isWeightHiddenFrom(viewerId);

        return new FeedDetailResponse(
                card.feedId(),
                workout.workoutId(),
                AuthorResponse.from(author),
                workout.title(),
                card.content(),
                card.visibility(),
                workout.startedAt(),
                workout.activeDuration(),
                workout.exerciseCount(),
                workout.setCount(),
                card.hideWeight(),
                card.hideHeartRate(),
                weightHidden ? null : workout.totalVolume(),
                weightHidden ? null : workout.maxWeight(),
                workout.primaryMuscles().stream().map(MuscleResponse::from).toList(),
                workout.secondaryMuscles().stream().map(MuscleResponse::from).toList(),
                reactionCounts.likeCountOf(card.feedId()),
                likedByMe,
                reactionCounts.commentCountOf(card.feedId()),
                card.createdAt());
    }
}
