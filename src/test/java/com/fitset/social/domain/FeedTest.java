package com.fitset.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FeedTest {

    private Workout 기록(Instant startedAt) {
        return WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID(), startedAt, startedAt.plusSeconds(3600))
                .toWorkout(UUID.randomUUID());
    }

    @Nested
    class 피드는_공유_시점의_운동_기록을_복사한다 {

        @Test
        void 시작_시각_지속_시간_총_중량_근육을_그대로_갖는다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            Feed feed = FeedFixture.benchFeed(userId);

            // then
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
            assertThat(feed.getActiveDuration()).isEqualTo(WorkoutFixture.ACTIVE_DURATION_SECONDS);
            assertThat(feed.getTotalVolume()).isEqualByComparingTo(new BigDecimal("1080.00"));
            assertThat(feed.primaryMuscles()).extracting(FeedMuscle::getName).containsExactly("가슴");
            assertThat(feed.secondaryMuscles()).extracting(FeedMuscle::getName).containsExactly("삼두");
        }
    }

    @Nested
    class 제목은_요일_시간대_주동근육으로_만든다 {

        @ParameterizedTest
        @CsvSource({
                "2026-07-02T18:30:00Z, 금요일 새벽 가슴·삼두 운동",
                "2026-07-03T00:00:00Z, 금요일 아침 가슴·삼두 운동",
                "2026-07-03T03:00:00Z, 금요일 오후 가슴·삼두 운동",
                "2026-07-03T09:00:00Z, 금요일 저녁 가슴·삼두 운동",
                "2026-07-03T13:30:00Z, 금요일 밤 가슴·삼두 운동",
                "2026-07-04T22:00:00Z, 일요일 아침 가슴·삼두 운동",
        })
        void KST_기준_요일과_시간대를_붙인다(String startedAt, String expected) {
            List<Muscle> primary = List.of(MuscleFixture.chestEntity(), MuscleFixture.tricepsEntity());

            Feed feed = new Feed(기록(Instant.parse(startedAt)), primary, List.of());

            assertThat(feed.getTitle()).isEqualTo(expected);
        }

        @Test
        void 주동_근육이_없으면_근육_없이_만든다() {
            Feed feed = new Feed(기록(Instant.parse("2026-07-03T09:00:00Z")), List.of(), List.of());

            assertThat(feed.getTitle()).isEqualTo("금요일 저녁 운동");
        }
    }

    @Nested
    class 사용자는_본인_피드만_삭제할_수_있다 {

        @Test
        void 소유자가_아니면_FEED_FORBIDDEN_예외() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());

            assertThatThrownBy(() -> feed.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Feed feed = FeedFixture.benchFeed(ownerId);

            assertThatCode(() -> feed.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }
}
