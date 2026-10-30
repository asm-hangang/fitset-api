package com.fitset.api.social.comment.dto;

import com.fitset.core.domain.social.comment.FeedComment;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank String content
) {

    public FeedComment toComment(UUID feedId, UUID userId) {
        return new FeedComment(feedId, userId, content);
    }
}
