package com.fitset.domain.social.feed.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 수")
class FeedCountsTest {

    private final UUID counted = UUID.randomUUID();
    private final FeedCounts counts = new FeedCounts(List.of(new FeedCount(counted, 3L)));

    @Nested
    @DisplayName("피드별 수를 답할 때")
    class CountOf {

        @Test
        @DisplayName("집계된 대상은 센 만큼을 돌려준다")
        void returnsCountedValue() {
            assertThat(counts.countOf(counted)).isEqualTo(3L);
        }

        @Test
        @DisplayName("집계에 없는 대상은 0 을 돌려준다")
        void returnsZeroWhenNotCounted() {
            assertThat(counts.countOf(UUID.randomUUID())).isZero();
        }
    }
}
