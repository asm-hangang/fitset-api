package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedSharingTest {

    @Nested
    class 고르지_않은_공유_옵션은_기본값을_따른다 {

        @Test
        void 무게_숨기기를_비우면_무게를_보인다() {
            assertThat(new FeedSharing(FeedVisibility.PUBLIC, null, false).isHideWeight()).isFalse();
        }

        @Test
        void 심박_숨기기를_비우면_심박을_숨긴다() {
            assertThat(new FeedSharing(FeedVisibility.PUBLIC, false, null).isHideHeartRate()).isTrue();
        }

        @Test
        void 고른_값은_그대로_따른다() {
            FeedSharing sharing = new FeedSharing(FeedVisibility.PUBLIC, true, false);

            assertThat(sharing.isHideWeight()).isTrue();
            assertThat(sharing.isHideHeartRate()).isFalse();
        }
    }

    @Nested
    class 숨긴_값은_작성자_외에게만_가린다 {

        private final FeedSharing sharing = new FeedSharing(FeedVisibility.PUBLIC, true, true);

        @Test
        void 작성자에겐_무게와_심박을_가리지_않는다() {
            assertThat(sharing.isWeightHiddenFrom(true)).isFalse();
            assertThat(sharing.isHeartRateHiddenFrom(true)).isFalse();
        }

        @Test
        void 다른_사람에겐_무게와_심박을_가린다() {
            assertThat(sharing.isWeightHiddenFrom(false)).isTrue();
            assertThat(sharing.isHeartRateHiddenFrom(false)).isTrue();
        }

        @Test
        void 숨기지_않았으면_다른_사람에게도_보인다() {
            FeedSharing open = new FeedSharing(FeedVisibility.PUBLIC, false, false);

            assertThat(open.isWeightHiddenFrom(false)).isFalse();
            assertThat(open.isHeartRateHiddenFrom(false)).isFalse();
        }
    }

    @Nested
    class 비공개_피드는_작성자만_본다 {

        @Test
        void 비공개면_작성자만_볼_수_있다() {
            FeedSharing sharing = new FeedSharing(FeedVisibility.PRIVATE, false, true);

            assertThat(sharing.isVisibleTo(true)).isTrue();
            assertThat(sharing.isVisibleTo(false)).isFalse();
        }
    }
}
