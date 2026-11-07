package com.fitset.domain.social.feed.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 공개 범위")
class FeedVisibilityTest {

    @Nested
    @DisplayName("보이는 공개 범위를 정할 때")
    class VisibleTo {

        @Test
        @DisplayName("작성자 본인은 모든 공개 범위를 본다")
        void authorSeesAll() {
            assertThat(FeedVisibility.visibleTo(true))
                    .containsExactly(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE);
        }

        @Test
        @DisplayName("그 밖의 사람은 공개만 본다")
        void othersSeePublicOnly() {
            assertThat(FeedVisibility.visibleTo(false)).containsExactly(FeedVisibility.PUBLIC);
        }
    }
}
