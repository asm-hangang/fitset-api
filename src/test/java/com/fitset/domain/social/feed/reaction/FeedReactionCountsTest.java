package com.fitset.domain.social.feed.reaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("피드 반응 수")
class FeedReactionCountsTest {

    private final UUID feed = UUID.randomUUID();

    @Test
    @DisplayName("저장된 수에 아직 반영 안 된 증감을 더한다")
    void addsPendingToPersisted() {
        FeedReactionCounts counts = FeedReactionCounts.of(
                List.of(new FeedReactionCount(feed, 10, 3)),
                List.of(new FeedReactionCount(feed, 2, -1)));

        assertThat(counts.likeCountOf(feed)).isEqualTo(12);
        assertThat(counts.commentCountOf(feed)).isEqualTo(2);
    }

    @Test
    @DisplayName("없는 피드는 0 이고, 반영 순서가 엇갈려 음수가 되면 0 으로 보인다")
    void zeroForMissingAndNegative() {
        FeedReactionCounts counts = FeedReactionCounts.of(
                List.of(new FeedReactionCount(feed, 0, 0)),
                List.of(new FeedReactionCount(feed, -1, 0)));

        assertThat(counts.likeCountOf(feed)).isZero();
        assertThat(counts.likeCountOf(UUID.randomUUID())).isZero();
    }
}
