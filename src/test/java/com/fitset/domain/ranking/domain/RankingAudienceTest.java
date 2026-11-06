package com.fitset.domain.ranking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("랭킹 범위")
class RankingAudienceTest {

    @Nested
    @DisplayName("범위를 정할 때")
    class Restrict {

        @Test
        @DisplayName("전체면 사람을 거르지 않는다")
        void noRestrictionWhenEveryone() {
            assertThat(RankingAudience.everyone().restricted()).isFalse();
        }

        @Test
        @DisplayName("팔로잉이면 나와 내가 팔로우한 사람으로 거른다")
        void restrictsToMeAndFollowingsWhenFollowing() {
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
