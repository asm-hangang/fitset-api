package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedDetailResponse(
        UUID id,
        UserSummaryResponse author,
        String title,
        Instant startedAt,
        int activeDuration,
        BigDecimal totalVolume,
        List<FeedMuscleResponse> primaryMuscles,
        List<FeedMuscleResponse> secondaryMuscles,
        long likeCount,
        boolean likedByMe,
        List<InnerCommentResponse> comments,
        Instant createdAt
) {

    public static FeedDetailResponse of(
            Feed feed,
            List<FeedComment> comments,
            List<UserProfile> participants,
            long likeCount,
            boolean likedByMe
    ) {
        Map<UUID, UserProfile> profileByUserId = participants.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new FeedDetailResponse(
                feed.getId(),
                UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                feed.getTitle(),
                feed.getStartedAt(),
                feed.getActiveDuration(),
                feed.getTotalVolume(),
                FeedMuscleResponse.ofAll(feed.primaryMuscles()),
                FeedMuscleResponse.ofAll(feed.secondaryMuscles()),
                likeCount,
                likedByMe,
                comments.stream()
                        .map(comment -> InnerCommentResponse.of(comment, profileByUserId.get(comment.getUserId())))
                        .toList(),
                feed.getCreatedAt());
    }

    public record InnerCommentResponse(
            UUID id,
            UserSummaryResponse author,
            String content,
            Instant createdAt
    ) {

        static InnerCommentResponse of(FeedComment comment, UserProfile author) {
            return new InnerCommentResponse(
                    comment.getId(), UserSummaryResponse.of(author), comment.getContent(), comment.getCreatedAt());
        }
    }
}
