package com.fitset.core.domain.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RankingAudienceTest {

    @Nested
    class 랭킹_범위는_전체이거나_나와_팔로잉이다 {

        @Test
        void 전체면_사람을_거르지_않는다() {
            assertThat(RankingAudience.everyone().restricted()).isFalse();
        }

        @Test
        void 팔로잉이면_나와_내가_팔로우한_사람으로_거른다() {
            // given
            UUID me = UUID.randomUUID();
            UUID friend = UUID.randomUUID();

            // when
            RankingAudience audience = RankingAudience.followingOf(me, List.of(friend));

            // then
            assertThat(audience.restricted()).isTrue();
            assertThat(audience.userIds()).containsExactlyInAnyOrder(me, friend);
        }
    }
}
