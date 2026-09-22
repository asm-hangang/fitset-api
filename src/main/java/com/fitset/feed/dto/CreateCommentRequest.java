package com.fitset.feed.dto;

import com.fitset.feed.domain.Feed;
import com.fitset.feed.domain.FeedComment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank @Size(max = 500) String content
) {

    public FeedComment addTo(Feed feed, UUID userId) {
        return feed.addComment(userId, content);
    }
}
