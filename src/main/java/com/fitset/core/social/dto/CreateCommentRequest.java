package com.fitset.core.social.dto;

import com.fitset.core.social.domain.FeedComment;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank String content
) {

    public FeedComment toComment(UUID feedId, UUID userId) {
        return new FeedComment(feedId, userId, content);
    }
}
