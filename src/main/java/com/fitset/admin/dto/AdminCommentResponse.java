package com.fitset.admin.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.FeedComment;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdminCommentResponse(
        UUID id,
        UUID feedId,
        UUID userId,
        String nickname,
        String content,
        Instant createdAt
) {

    public static List<AdminCommentResponse> ofAll(List<FeedComment> comments, List<UserProfile> authors) {
        Map<UUID, UserProfile> authorByUserId = authors.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return comments.stream()
                .map(comment -> new AdminCommentResponse(
                        comment.getId(),
                        comment.getFeedId(),
                        comment.getUserId(),
                        authorByUserId.containsKey(comment.getUserId())
                                ? authorByUserId.get(comment.getUserId()).getNickname()
                                : null,
                        comment.getContent(),
                        comment.getCreatedAt()))
                .toList();
    }
}
