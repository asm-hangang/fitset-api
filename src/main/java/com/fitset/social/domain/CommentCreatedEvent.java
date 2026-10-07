package com.fitset.social.domain;

public record CommentCreatedEvent(
        Feed feed,
        FeedComment comment
) {
}
