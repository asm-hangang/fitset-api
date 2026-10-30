package com.fitset.api.social.comment.dto;

import com.fitset.core.domain.social.comment.FeedComment;
import java.util.UUID;

public record CreateCommentResponse(
        UUID commentId
) {

    public static CreateCommentResponse from(FeedComment comment) {
        return new CreateCommentResponse(comment.getId());
    }
}
