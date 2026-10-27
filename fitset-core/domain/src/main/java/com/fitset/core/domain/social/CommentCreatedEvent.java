package com.fitset.core.domain.social;

public record CommentCreatedEvent(
        Feed feed,
        FeedComment comment
) {
}
