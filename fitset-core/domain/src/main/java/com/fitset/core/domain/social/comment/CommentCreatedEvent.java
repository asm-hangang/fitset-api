package com.fitset.core.domain.social.comment;

import com.fitset.core.domain.social.feed.Feed;

public record CommentCreatedEvent(
        Feed feed,
        FeedComment comment
) {
}
