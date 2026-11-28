package com.fitset.core.social.event;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;

public record CommentCreatedEvent(
        Feed feed,
        FeedComment comment
) {
}
