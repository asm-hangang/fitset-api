package com.fitset.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.domain.workout.Workout;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드")
class FeedTest {

    @Nested
    @DisplayName("타임라인에 보일지 판단할 때")
    class IsOnTimelineOf {

        private final UUID owner = UUID.randomUUID();
        private final UUID followee = UUID.randomUUID();

        @Test
        @DisplayName("팔로잉의 공개 피드는 보인다")
        void showsFolloweePublicFeed() {
            Feed feed = FeedFixture.benchFeed(followee, FeedVisibility.PUBLIC, false);

            assertThat(feed.isOnTimelineOf(owner, Set.of(owner, followee))).isTrue();
        }

        @Test
        @DisplayName("팔로잉의 비공개 피드는 보이지 않는다")
        void hidesFolloweePrivateFeed() {
            Feed feed = FeedFixture.benchFeed(followee, FeedVisibility.PRIVATE, false);

            assertThat(feed.isOnTimelineOf(owner, Set.of(owner, followee))).isFalse();
        }

        @Test
        @DisplayName("내 비공개 피드는 보인다")
        void showsOwnPrivateFeed() {
            Feed feed = FeedFixture.benchFeed(owner, FeedVisibility.PRIVATE, false);

            assertThat(feed.isOnTimelineOf(owner, Set.of(owner))).isTrue();
        }

        @Test
        @DisplayName("팔로우를 끊은 사용자의 피드는 공개여도 보이지 않는다")
        void hidesUnfollowedAuthorFeed() {
            Feed feed = FeedFixture.benchFeed(followee, FeedVisibility.PUBLIC, false);

            assertThat(feed.isOnTimelineOf(owner, Set.of(owner))).isFalse();
        }
    }

    @Nested
    @DisplayName("팔로워에게 보이는지 판단할 때")
    class IsVisibleToFollowers {

        @Test
        @DisplayName("공개 피드만 팔로워에게 보인다")
        void onlyPublicIsVisibleToFollowers() {
            assertThat(FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false).isVisibleToFollowers()).isTrue();
            assertThat(FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PRIVATE, false).isVisibleToFollowers()).isFalse();
        }
    }

    @Nested
    @DisplayName("볼 수 있는지 확인할 때")
    class VerifyVisibleTo {

        @Test
        @DisplayName("공개면 누구에게나 보인다")
        void passesWhenPublic() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThatCode(() -> feed.verifyVisibleTo(UUID.randomUUID(), false)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("비공개면 작성자가 아니면 FEED_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenPrivateAndNotAuthor() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PRIVATE, false);

            assertThatThrownBy(() -> feed.verifyVisibleTo(UUID.randomUUID(), false))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("비공개도 작성자에게는 보인다")
        void passesWhenPrivateAndAuthor() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId, FeedVisibility.PRIVATE, false);

            assertThatCode(() -> feed.verifyVisibleTo(ownerId, false)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("차단 관계면 공개여도 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenBlockedEvenIfPublic() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThatThrownBy(() -> feed.verifyVisibleTo(UUID.randomUUID(), true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("무게를 가리는지 볼 때")
    class IsWeightHiddenFrom {

        @Test
        @DisplayName("작성자가 아니면 숨긴다")
        void hidesFromNonAuthor() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, true);

            assertThat(feed.isWeightHiddenFrom(UUID.randomUUID())).isTrue();
        }

        @Test
        @DisplayName("작성자에게는 보인다")
        void showsToAuthor() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId, FeedVisibility.PUBLIC, true);

            assertThat(feed.isWeightHiddenFrom(ownerId)).isFalse();
        }

        @Test
        @DisplayName("숨기지 않았으면 누구에게나 보인다")
        void showsToAnyoneWhenNotHidden() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID(), FeedVisibility.PUBLIC, false);

            assertThat(feed.isWeightHiddenFrom(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    @DisplayName("심박을 가리는지 볼 때")
    class IsHeartRateHiddenFrom {

        @Test
        @DisplayName("작성자가 아니면 숨긴다")
        void hidesFromNonAuthor() {
            Feed feed = FeedFixture.benchFeedWithHeartRate(UUID.randomUUID(), true);

            assertThat(feed.isHeartRateHiddenFrom(UUID.randomUUID())).isTrue();
        }

        @Test
        @DisplayName("작성자에게는 보인다")
        void showsToAuthor() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeedWithHeartRate(ownerId, true);

            assertThat(feed.isHeartRateHiddenFrom(ownerId)).isFalse();
        }

        @Test
        @DisplayName("숨기지 않았으면 누구에게나 보인다")
        void showsToAnyoneWhenNotHidden() {
            Feed feed = FeedFixture.benchFeedWithHeartRate(UUID.randomUUID(), false);

            assertThat(feed.isHeartRateHiddenFrom(UUID.randomUUID())).isFalse();
        }
    }

    @Nested
    @DisplayName("한마디 길이를 검사할 때")
    class ContentLength {

        @Test
        @DisplayName("오백 자면 만들어진다")
        void createdWithFiveHundredChars() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            assertThatCode(() -> new Feed(workout, "가".repeat(500), new FeedSharing(FeedVisibility.PUBLIC, false, false)))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("공백만 있는 본문은 null 로 저장한다")
        void storesNullWhenContentBlank() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            Feed feed = new Feed(workout, "   ", new FeedSharing(FeedVisibility.PUBLIC, false, false));

            assertThat(feed.getContent()).isNull();
        }

        @Test
        @DisplayName("오백 자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverFiveHundredChars() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());

            assertThatThrownBy(() -> new Feed(workout, "가".repeat(501), new FeedSharing(FeedVisibility.PUBLIC, false, false)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
