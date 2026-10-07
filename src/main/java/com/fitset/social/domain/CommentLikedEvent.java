package com.fitset.social.domain;

import java.util.UUID;

public record CommentLikedEvent(
        FeedComment comment,
        UUID userId
) {
}
