package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("공유된 운동")
class SharedWorkoutTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final Workout workout = FeedFixture.benchWorkout(owner);

    private SharedWorkout sharedBy(Feed feed) {
        return new SharedWorkout(workout, feed);
    }

    @Nested
    @DisplayName("볼 수 있는지 확인할 때")
    class VerifyVisibleTo {

        @Test
        @DisplayName("피드로 공유하지 않은 운동을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsUnshared() {
            assertThatThrownBy(() -> new SharedWorkout(workout, null).verifyVisibleTo(stranger, false))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        @DisplayName("피드로 공유하지 않은 운동도 주인은 본다")
        void ownerSeesUnshared() {
            assertThatCode(() -> new SharedWorkout(workout, null).verifyVisibleTo(owner, false))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("공개 피드로 공유한 운동은 남도 본다")
        void strangerSeesPubliclyShared() {
            SharedWorkout shared = sharedBy(FeedFixture.feedOf(workout, FeedVisibility.PUBLIC, false));

            assertThatCode(() -> shared.verifyVisibleTo(stranger, false)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("비공개 피드로 공유한 운동을 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsPrivatelyShared() {
            SharedWorkout shared = sharedBy(FeedFixture.feedOf(workout, FeedVisibility.PRIVATE, false));

            assertThatThrownBy(() -> shared.verifyVisibleTo(stranger, false))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenBlocked() {
            SharedWorkout shared = sharedBy(FeedFixture.feedOf(workout, FeedVisibility.PUBLIC, false));

            assertThatThrownBy(() -> shared.verifyVisibleTo(stranger, true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("무게와 심박을 가리는지 볼 때")
    class IsHiddenFrom {

        @Test
        @DisplayName("피드로 공유하지 않은 운동은 아무것도 가리지 않는다")
        void hidesNothingWhenUnshared() {
            SharedWorkout shared = new SharedWorkout(workout, null);

            assertThat(shared.isWeightHiddenFrom(owner)).isFalse();
            assertThat(shared.isHeartRateHiddenFrom(owner)).isFalse();
            assertThat(shared.feedId()).isNull();
        }

        @Test
        @DisplayName("무게를 숨긴 피드면 남에게만 무게를 가린다")
        void hidesWeightOnlyFromStranger() {
            SharedWorkout shared = sharedBy(FeedFixture.feedOf(workout, FeedVisibility.PUBLIC, true));

            assertThat(shared.isWeightHiddenFrom(stranger)).isTrue();
            assertThat(shared.isWeightHiddenFrom(owner)).isFalse();
        }

        @Test
        @DisplayName("심박을 숨긴 피드면 남에게만 심박을 가린다")
        void hidesHeartRateOnlyFromStranger() {
            SharedWorkout shared = sharedBy(FeedFixture.benchFeedWithHeartRate(owner, true));

            assertThat(shared.isHeartRateHiddenFrom(stranger)).isTrue();
            assertThat(shared.isHeartRateHiddenFrom(owner)).isFalse();
        }
    }
}
