package com.fitset.domain.social.comment;

import java.util.UUID;

public record CommentLikedEvent(
        FeedComment comment,
        UUID userId
) {
}
