package com.fitset.domain.social.comment;

import com.fitset.domain.social.feed.Feed;

public record CommentCreatedEvent(
        Feed feed,
        FeedComment comment
) {
}
