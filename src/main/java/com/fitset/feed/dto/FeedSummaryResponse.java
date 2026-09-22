package com.fitset.feed.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.feed.domain.Feed;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedSummaryResponse(
        UUID id,
        UserSummaryResponse author,
        String title,
        Instant startedAt,
        int activeDuration,
        BigDecimal totalVolume,
        List<FeedMuscleResponse> primaryMuscles,
        List<FeedMuscleResponse> secondaryMuscles,
        int likeCount,
        boolean likedByMe,
        List<UserSummaryResponse> recentLikers,
        int commentCount,
        Instant createdAt
) {

    public static List<FeedSummaryResponse> ofAll(
            List<Feed> feeds,
            List<UserProfile> participants,
            UUID loginUserId
    ) {
        Map<UUID, UserProfile> profileByUserId = participants.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return feeds.stream().map(feed -> of(feed, profileByUserId, loginUserId)).toList();
    }

    static FeedSummaryResponse of(Feed feed, Map<UUID, UserProfile> profileByUserId, UUID loginUserId) {
        return new FeedSummaryResponse(
                feed.getId(),
                UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                feed.getTitle(),
                feed.getStartedAt(),
                feed.getActiveDuration(),
                feed.getTotalVolume(),
                FeedMuscleResponse.ofAll(feed.primaryMuscles()),
                FeedMuscleResponse.ofAll(feed.secondaryMuscles()),
                feed.likeCount(),
                feed.isLikedBy(loginUserId),
                feed.recentLikerUserIds().stream()
                        .map(userId -> UserSummaryResponse.of(profileByUserId.get(userId)))
                        .toList(),
                feed.commentCount(),
                feed.getCreatedAt());
    }
}
