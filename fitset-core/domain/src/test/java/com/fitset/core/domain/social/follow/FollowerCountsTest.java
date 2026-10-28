package com.fitset.core.domain.social.follow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FollowerCountsTest {

    private final UUID counted = UUID.randomUUID();
    private final FollowerCounts counts = new FollowerCounts(List.of(new FollowerCount(counted, 3L)));

    @Nested
    class 사용자별_팔로워_수를_답한다 {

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
