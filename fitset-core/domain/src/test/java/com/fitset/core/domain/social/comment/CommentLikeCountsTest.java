package com.fitset.core.domain.social.comment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CommentLikeCountsTest {

    private final UUID counted = UUID.randomUUID();
    private final CommentLikeCounts counts = new CommentLikeCounts(List.of(new CommentLikeCount(counted, 3L)));

    @Nested
    class 댓글별_좋아요_수를_답한다 {

        @Test
        void 집계된_대상은_센_만큼이다() {
            assertThat(counts.countOf(counted)).isEqualTo(3L);
        }

        @Test
        void 집계에_없는_대상은_0_이다() {
            assertThat(counts.countOf(UUID.randomUUID())).isZero();
        }
    }
}
