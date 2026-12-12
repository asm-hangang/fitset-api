package com.fitset.core.social.domain;

import java.util.List;
import java.util.UUID;

public record CommentLikeCounts(List<CommentLikeCount> values) {

    public CommentLikeCounts {
        values = List.copyOf(values);
    }

    public long countOf(UUID commentId) {
        return values.stream()
                .filter(count -> count.commentId().equals(commentId))
                .mapToLong(CommentLikeCount::count)
                .findFirst()
                .orElse(0);
    }
}
