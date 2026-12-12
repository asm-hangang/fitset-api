package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("추천 제외 대상")
class RecommendationExclusionsTest {
    @Nested
    @DisplayName("추천에서 제외할 회원을 정할 때")
    class Of {
        private final UUID me = UUID.randomUUID();

        @Test
        @DisplayName("팔로우와 차단 관계가 없으면 자신만 제외한다")
        void excludesSelf() {
            RecommendationExclusions exclusions = RecommendationExclusions.of(me, List.of(), List.of());

            assertThat(exclusions.userIds()).containsExactly(me);
        }

        @Test
        @DisplayName("자신과 팔로우한 회원, 차단 관계인 회원을 중복 없이 제외한다")
        void combinesExclusions() {
            UUID followed = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            UUID both = UUID.randomUUID();

            RecommendationExclusions exclusions =
                    RecommendationExclusions.of(me, List.of(followed, both), List.of(blocked, both));

            assertThat(exclusions.userIds()).containsExactlyInAnyOrder(me, followed, blocked, both);
        }
    }
}
