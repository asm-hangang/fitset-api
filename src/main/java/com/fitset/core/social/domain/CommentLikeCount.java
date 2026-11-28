package com.fitset.core.social.domain;

import java.util.UUID;

public record CommentLikeCount(
        UUID commentId,
        long count
) {
}
