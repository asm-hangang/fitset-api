package com.fitset.social.dto;

import com.fitset.social.domain.FeedComment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank @Size(max = 500) String content
) {

    public FeedComment toComment(UUID feedId, UUID userId) {
        return new FeedComment(feedId, userId, content);
    }
}
