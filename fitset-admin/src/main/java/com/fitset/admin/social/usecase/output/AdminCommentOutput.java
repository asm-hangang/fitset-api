package com.fitset.admin.social.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.user.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdminCommentOutput(
        UUID id,
        UUID feedId,
        UUID userId,
        String nickname,
        String content,
        Instant createdAt
) {

    public static List<AdminCommentOutput> ofAll(List<FeedComment> comments, List<UserProfile> authors) {
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));

        return comments.stream()
                .map(comment -> new AdminCommentOutput(
                        comment.getId(),
                        comment.getFeedId(),
                        comment.getUserId(),
                        authorByUserId.containsKey(comment.getUserId()) ? authorByUserId.get(comment.getUserId()).getNickname() : null,
                        comment.getContent(),
                        comment.getCreatedAt()))
                .toList();
    }
}
