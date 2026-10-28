package com.fitset.core.domain.social.comment;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.util.Streamable;

public record CommentLikeCounts(List<CommentLikeCount> values) implements Streamable<CommentLikeCount> {

    public CommentLikeCounts {
        values = List.copyOf(values);
    }

    public static CommentLikeCounts valueOf(Streamable<CommentLikeCount> counts) {
        return new CommentLikeCounts(counts.toList());
    }

    @Override
    public Iterator<CommentLikeCount> iterator() {
        return values.iterator();
    }

    public long countOf(UUID commentId) {
        return values.stream()
                .filter(count -> count.commentId().equals(commentId))
                .mapToLong(CommentLikeCount::count)
                .findFirst()
                .orElse(0);
    }
}
