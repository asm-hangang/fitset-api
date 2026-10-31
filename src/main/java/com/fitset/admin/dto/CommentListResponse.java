package com.fitset.admin.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.user.profile.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record CommentListResponse(
        List<CommentResponse> items,
        boolean hasNext
) {

    public record CommentResponse(
            UUID id,
            UUID feedId,
            UUID userId,
            @Nullable String nickname,
            String content,
            Instant createdAt
    ) {
    }

    public static CommentListResponse of(Slice<FeedComment> comments, List<UserProfile> authors) {
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new CommentListResponse(
                comments.getContent().stream()
                        .map(comment -> toComment(comment, nicknameOf(authorByUserId, comment.getUserId())))
                        .toList(),
                comments.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> authorByUserId, UUID userId) {
        return Optional.ofNullable(authorByUserId.get(userId)).map(profile -> profile.getNickname().getValue()).orElse(null);
    }

    private static CommentResponse toComment(FeedComment comment, @Nullable String nickname) {
        return new CommentResponse(
                comment.getId(),
                comment.getFeedId(),
                comment.getUserId(),
                nickname,
                comment.getContent(),
                comment.getCreatedAt());
    }
}
