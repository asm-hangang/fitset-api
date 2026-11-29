package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 공유 옵션")
class FeedSharingTest {

    @Nested
    @DisplayName("기본값을 정할 때")
    class Defaults {

        @Test
        @DisplayName("무게 숨기기를 비우면 무게를 보인다")
        void showsWeightWhenHideWeightNull() {
            assertThat(new FeedSharing(FeedVisibility.PUBLIC, null, false).isHideWeight())
                    .isFalse();
        }

        @Test
        @DisplayName("심박 숨기기를 비우면 심박을 숨긴다")
        void hidesHeartRateWhenHideHeartRateNull() {
            assertThat(new FeedSharing(FeedVisibility.PUBLIC, false, null).isHideHeartRate())
                    .isTrue();
        }

        @Test
        @DisplayName("고른 값은 그대로 따른다")
        void keepsChosenValues() {
            FeedSharing sharing = new FeedSharing(FeedVisibility.PUBLIC, true, false);

            assertThat(sharing.isHideWeight()).isTrue();
            assertThat(sharing.isHideHeartRate()).isFalse();
        }
    }

    @Nested
    @DisplayName("숨긴 값을 가릴 때")
    class HiddenFrom {

        private final FeedSharing sharing = new FeedSharing(FeedVisibility.PUBLIC, true, true);

        @Test
        @DisplayName("작성자에겐 무게와 심박을 가리지 않는다")
        void doesNotHideFromAuthor() {
            assertThat(sharing.isWeightHiddenFrom(true)).isFalse();
            assertThat(sharing.isHeartRateHiddenFrom(true)).isFalse();
        }

        @Test
        @DisplayName("다른 사람에겐 무게와 심박을 가린다")
        void hidesFromOthers() {
            assertThat(sharing.isWeightHiddenFrom(false)).isTrue();
            assertThat(sharing.isHeartRateHiddenFrom(false)).isTrue();
        }

        @Test
        @DisplayName("숨기지 않았으면 다른 사람에게도 보인다")
        void showsToOthersWhenNotHidden() {
            FeedSharing open = new FeedSharing(FeedVisibility.PUBLIC, false, false);

            assertThat(open.isWeightHiddenFrom(false)).isFalse();
            assertThat(open.isHeartRateHiddenFrom(false)).isFalse();
        }
    }

    @Nested
    @DisplayName("볼 수 있는지 정할 때")
    class VisibleTo {

        @Test
        @DisplayName("비공개면 작성자만 볼 수 있다")
        void onlyAuthorSeesPrivate() {
            FeedSharing sharing = new FeedSharing(FeedVisibility.PRIVATE, false, true);

            assertThat(sharing.isVisibleTo(true)).isTrue();
            assertThat(sharing.isVisibleTo(false)).isFalse();
        }
    }
}
