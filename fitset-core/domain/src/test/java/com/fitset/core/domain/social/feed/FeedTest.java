package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.workout.Workout;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FeedTest {

    @Nested
    class 피드는_공개_범위_안의_사람에게만_보인다 {

        @Test
        void 공개면_누구에게나_보인다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThatCode(() -> feed.verifyVisibleTo(UUID.randomUUID(), false)).doesNotThrowAnyException();
        }

        @Test
        void 비공개면_작성자가_아니면_FEED_FORBIDDEN_예외() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PRIVATE, false);

            assertThatThrownBy(() -> feed.verifyVisibleTo(UUID.randomUUID(), false))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        void 비공개도_작성자에게는_보인다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId, FeedVisibility.PRIVATE, false);

            assertThatCode(() -> feed.verifyVisibleTo(ownerId, false)).doesNotThrowAnyException();
        }

        @Test
        void 차단_관계면_공개여도_FEED_NOT_FOUND_예외() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThatThrownBy(() -> feed.verifyVisibleTo(UUID.randomUUID(), true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

    @Nested
    class 무게_숨기기면_작성자_말고는_중량을_볼_수_없다 {

        @Test
        void 작성자가_아니면_숨긴다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, true);

            assertThat(feed.isWeightHiddenFrom(UUID.randomUUID())).isTrue();
        }

        @Test
        void 작성자에게는_보인다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId, FeedVisibility.PUBLIC, true);

            assertThat(feed.isWeightHiddenFrom(ownerId)).isFalse();
        }

        @Test
        void 숨기지_않았으면_누구에게나_보인다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThat(feed.isWeightHiddenFrom(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    class 심박_숨기기면_작성자_말고는_심박_요약을_볼_수_없다 {

        @Test
        void 작성자가_아니면_숨긴다() {
            Feed feed = FeedFixture.benchFeedWithHeartRate(UUID.randomUUID(), true);

            assertThat(feed.isHeartRateHiddenFrom(UUID.randomUUID())).isTrue();
        }

        @Test
        void 작성자에게는_보인다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeedWithHeartRate(ownerId, true);

            assertThat(feed.isHeartRateHiddenFrom(ownerId)).isFalse();
        }

        @Test
        void 숨기지_않았으면_누구에게나_보인다() {
            Feed feed = FeedFixture.benchFeedWithHeartRate(UUID.randomUUID(), false);

            assertThat(feed.isHeartRateHiddenFrom(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    class 피드_한마디는_500자_이하다 {

        @Test
        void 오백자면_만들어진다() {
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            assertThatCode(() -> new Feed(workout, "가".repeat(500), new FeedSharing(FeedVisibility.PUBLIC, false, false)))
                    .doesNotThrowAnyException();
        }

        @Test
        void 오백자를_넘으면_INVALID_REQUEST_예외() {
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            assertThatThrownBy(() -> new Feed(workout, "가".repeat(501), new FeedSharing(FeedVisibility.PUBLIC, false, false)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
