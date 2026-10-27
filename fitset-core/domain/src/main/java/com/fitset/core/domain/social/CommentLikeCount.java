package com.fitset.core.domain.social;

import java.util.UUID;

public record CommentLikeCount(
        UUID commentId,
        long count
) {
}
