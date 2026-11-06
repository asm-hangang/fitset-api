package com.fitset.api.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.social.feed.domain.FeedAuthor;
import com.fitset.domain.social.feed.domain.FeedCard;
import com.fitset.domain.social.feed.domain.FeedReactionCounts;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.domain.FeedWorkoutCard;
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

    public static FeedListResponse of(
            UUID viewerId,
            List<FeedCard> cards,
            List<FeedAuthor> authors,
            FeedReactionCounts reactionCounts,
            List<UUID> likedFeedIds,
            boolean hasNext
    ) {
        Map<UUID, FeedAuthor> authorByUserId = authors.stream().collect(toMap(FeedAuthor::userId, identity()));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return new FeedListResponse(cards.stream()
                .filter(card -> authorByUserId.containsKey(card.userId()))
                .map(card -> toFeed(
                        viewerId,
                        card,
                        requireNonNull(authorByUserId.get(card.userId())),
                        reactionCounts.likeCountOf(card.feedId()),
                        likedFeedIdSet.contains(card.feedId()),
                        reactionCounts.commentCountOf(card.feedId())))
                .toList(),
                hasNext);
    }

    private static FeedResponse toFeed(
            UUID viewerId,
            FeedCard card,
            FeedAuthor author,
            long likeCount,
            boolean likedByMe,
            long commentCount
    ) {
        FeedWorkoutCard workout = card.workout();
        boolean weightHidden = card.isWeightHiddenFrom(viewerId);

        return new FeedResponse(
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
                likeCount,
                likedByMe,
                commentCount,
                card.createdAt());
    }
}
