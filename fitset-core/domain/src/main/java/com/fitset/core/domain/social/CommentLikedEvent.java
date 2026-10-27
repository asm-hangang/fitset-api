package com.fitset.core.domain.social;

import java.util.UUID;

public record CommentLikedEvent(
        FeedComment comment,
        UUID userId
) {
}
