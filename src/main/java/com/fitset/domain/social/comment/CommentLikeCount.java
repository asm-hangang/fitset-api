package com.fitset.domain.social.comment;

import java.util.UUID;

public record CommentLikeCount(
        UUID commentId,
        long count
) {
}
