package com.fitset.core.social.event;

import com.fitset.core.social.domain.FeedComment;
import java.util.UUID;

public record CommentLikedEvent(
        FeedComment comment,
        UUID userId
) {
}
