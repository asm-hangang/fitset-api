package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("피드 반응 수")
class FeedReactionCountsTest {

    private final UUID feed = UUID.randomUUID();

    @Test
    @DisplayName("캐시에 있던 수와 컬럼에서 읽은 수를 피드별로 합친다")
    void mergesCachedAndPersisted() {
        UUID other = UUID.randomUUID();
        FeedReactionCounts counts = FeedReactionCounts.of(
                List.of(new FeedReactionCount(feed, 10, 3)), List.of(new FeedReactionCount(other, 2, 1)));

        assertThat(counts.likeCountOf(feed)).isEqualTo(10);
        assertThat(counts.commentCountOf(feed)).isEqualTo(3);
        assertThat(counts.likeCountOf(other)).isEqualTo(2);
        assertThat(counts.commentCountOf(other)).isEqualTo(1);
    }

    @Test
    @DisplayName("없는 피드는 0 이고, 증감 순서가 엇갈려 음수가 되면 0 으로 보인다")
    void zeroForMissingAndNegative() {
        FeedReactionCounts counts = FeedReactionCounts.of(List.of(new FeedReactionCount(feed, -1, 0)), List.of());

        assertThat(counts.likeCountOf(feed)).isZero();
        assertThat(counts.likeCountOf(UUID.randomUUID())).isZero();
    }

    @Test
    @DisplayName("수를 쥐고 있지 않은 피드만 요청 순서대로 고른다")
    void findsMissingFeedIdsInOrder() {
        UUID missing = UUID.randomUUID();
        UUID alsoMissing = UUID.randomUUID();
        FeedReactionCounts counts = FeedReactionCounts.of(List.of(new FeedReactionCount(feed, 10, 3)), List.of());

        assertThat(counts.missingFeedIdsAmong(List.of(missing, feed, alsoMissing)))
                .containsExactly(missing, alsoMissing);
    }

    @Test
    @DisplayName("새로 읽은 수를 합치면 두 쪽 피드의 수를 모두 답한다")
    void mergesWithOthers() {
        UUID other = UUID.randomUUID();
        FeedReactionCounts counts = FeedReactionCounts.of(List.of(new FeedReactionCount(feed, 10, 3)), List.of())
                .mergedWith(List.of(new FeedReactionCount(other, 2, 1)));

        assertThat(counts.likeCountOf(feed)).isEqualTo(10);
        assertThat(counts.commentCountOf(other)).isEqualTo(1);
    }
}
