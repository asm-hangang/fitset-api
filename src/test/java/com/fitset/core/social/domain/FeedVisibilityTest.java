package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 공개 범위")
class FeedVisibilityTest {

    @Nested
    @DisplayName("보이는 공개 범위를 정할 때")
    class VisibleTo {
        @Test
        @DisplayName("팔로워 타임라인에는 공개 피드만 보인다")
        void followersSeePublicOnly() {
            assertThat(FeedVisibility.visibleToFollowers()).containsExactly(FeedVisibility.PUBLIC);
        }

        @Test
        @DisplayName("작성자 본인은 모든 공개 범위를 본다")
        void authorSeesAll() {
            UUID author = UUID.randomUUID();
            assertThat(FeedVisibility.visibleTo(author, author))
                    .containsExactly(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE);
        }

        @Test
        @DisplayName("그 밖의 사람은 공개만 본다")
        void othersSeePublicOnly() {
            assertThat(FeedVisibility.visibleTo(UUID.randomUUID(), UUID.randomUUID()))
                    .containsExactly(FeedVisibility.PUBLIC);
        }
    }
}
