package com.fitset.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedVisibilityTest {

    @Nested
    class 보는_사람과의_관계로_보이는_공개_범위가_정해진다 {

        @Test
        void 작성자_본인은_모든_공개_범위를_본다() {
            assertThat(FeedVisibility.visibleTo(true, false))
                    .containsExactly(FeedVisibility.PUBLIC, FeedVisibility.FOLLOWERS, FeedVisibility.PRIVATE);
        }

        @Test
        void 팔로워는_전체_공개와_팔로워만을_본다() {
            assertThat(FeedVisibility.visibleTo(false, true))
                    .containsExactly(FeedVisibility.PUBLIC, FeedVisibility.FOLLOWERS);
        }

        @Test
        void 그_밖의_사람은_전체_공개만_본다() {
            assertThat(FeedVisibility.visibleTo(false, false)).containsExactly(FeedVisibility.PUBLIC);
        }
    }
}
