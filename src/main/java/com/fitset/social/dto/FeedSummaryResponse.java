package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.domain.FeedCount;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedSummaryResponse(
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
        long commentCount,
        Instant createdAt
) {

    public static List<FeedSummaryResponse> ofAll(
            UUID viewerId,
            List<Feed> feeds,
            List<UserProfile> authors,
            List<FeedCount> likeCounts,
            List<FeedCount> commentCounts,
            List<UUID> likedFeedIds
    ) {
        Map<UUID, UserProfile> profileByUserId = authors.stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByFeedId = likeCounts.stream()
                .collect(toMap(FeedCount::feedId, FeedCount::count));
        Map<UUID, Long> commentCountByFeedId = commentCounts.stream()
                .collect(toMap(FeedCount::feedId, FeedCount::count));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return feeds.stream()
                .map(feed -> new FeedSummaryResponse(
                        feed.getId(),
                        UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                        feed.getTitle(),
                        feed.getContent(),
                        feed.getVisibility(),
                        feed.getStartedAt(),
                        feed.getActiveDuration(),
                        feed.getExerciseCount(),
                        feed.getSetCount(),
                        feed.isHideWeight(),
                        feed.isWeightHiddenFrom(viewerId) ? null : feed.getTotalVolume(),
                        feed.isWeightHiddenFrom(viewerId) ? null : feed.getMaxWeight(),
                        FeedMuscleResponse.ofAll(feed.primaryMuscles()),
                        FeedMuscleResponse.ofAll(feed.secondaryMuscles()),
                        likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                        likedFeedIdSet.contains(feed.getId()),
                        commentCountByFeedId.getOrDefault(feed.getId(), 0L),
                        feed.getCreatedAt()))
                .toList();
    }
}
