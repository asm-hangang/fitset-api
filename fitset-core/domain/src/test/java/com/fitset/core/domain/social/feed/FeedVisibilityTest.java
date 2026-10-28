package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedVisibilityTest {

    @Nested
    class 보는_사람과의_관계로_보이는_공개_범위가_정해진다 {

        @Test
        void 작성자_본인은_모든_공개_범위를_본다() {
            assertThat(FeedVisibility.visibleTo(true))
                    .containsExactly(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE);
        }

        @Test
        void 그_밖의_사람은_공개만_본다() {
            assertThat(FeedVisibility.visibleTo(false)).containsExactly(FeedVisibility.PUBLIC);
        }
    }
}
