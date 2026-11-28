package com.fitset.api.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.user.profile.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record CommentListResponse(
        List<CommentResponse> items
) {

    public record CommentResponse(
            UUID id,
            AuthorResponse author,
            String content,
            long likeCount,
            boolean likedByMe,
            Instant createdAt
    ) {
    }

    public record AuthorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static AuthorResponse from(UserProfile profile) {
            return new AuthorResponse(profile.getUserId(), profile.getNickname().getValue(), profile.getProfileImageUrl().getValue());
        }
    }

    public static CommentListResponse of(
            List<FeedComment> comments,
            List<UserProfile> commenters,
            CommentLikeCounts likeCounts,
            List<UUID> likedCommentIds
    ) {
        Map<UUID, UserProfile> profileByUserId = commenters.stream().collect(toMap(UserProfile::getUserId, identity()));
        Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);

        return new CommentListResponse(comments.stream()
                .map(comment -> new CommentResponse(
                        comment.getId(),
                        AuthorResponse.from(requireNonNull(profileByUserId.get(comment.getUserId()))),
                        comment.getContent(),
                        likeCounts.countOf(comment.getId()),
                        likedCommentIdSet.contains(comment.getId()),
                        comment.getCreatedAt()))
                .toList());
    }
}
