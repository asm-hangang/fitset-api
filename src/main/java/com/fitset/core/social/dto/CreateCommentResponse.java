package com.fitset.core.social.dto;

import com.fitset.core.social.domain.FeedComment;
import java.util.UUID;

public record CreateCommentResponse(
        UUID commentId
) {

    public static CreateCommentResponse from(FeedComment comment) {
        return new CreateCommentResponse(comment.getId());
    }
}
