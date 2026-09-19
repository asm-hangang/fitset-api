package com.fitset.workout.domain;

import static com.fitset.exercise.domain.ExerciseType.DURATION;
import static com.fitset.exercise.domain.ExerciseType.REPS_ONLY;
import static com.fitset.exercise.domain.ExerciseType.WEIGHT_AND_REPS;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PersonalRecordScoreTest {

    private PersonalRecordCandidate 세트(String weight, int reps, int duration) {
        return new PersonalRecordCandidate(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                Instant.parse("2026-07-03T09:00:00Z"), new BigDecimal(weight), reps, duration);
    }

    @Nested
    class 중량_종목은_추정_1RM_으로_견준다 {

        @Test
        void 여러_번_들었으면_Epley_공식으로_환산한다() {
            // 80 x (1 + 10/30) = 106.666...
            assertThat(PersonalRecordScore.estimatedOneRepMax(new BigDecimal("80.00"), 10))
                    .isEqualByComparingTo("106.67");
        }

        // 1회는 환산할 게 없다. 공식을 그대로 태우면 들지도 않은 무게가 기록에 남는다.
        @Test
        void 한_번_들었으면_그_중량_그대로다() {
            assertThat(PersonalRecordScore.estimatedOneRepMax(new BigDecimal("100.00"), 1))
                    .isEqualByComparingTo("100.00");
        }

        // 최고 기록이 꼭 가장 무거운 세트는 아니다.
        @Test
        void 반복이_많으면_더_가벼운_중량이_더_높은_기록이_된다() {
            BigDecimal 저중량_고반복 = PersonalRecordScore.of(WEIGHT_AND_REPS, 세트("80.00", 10, 0));
            BigDecimal 고중량_한_번 = PersonalRecordScore.of(WEIGHT_AND_REPS, 세트("100.00", 1, 0));

            assertThat(저중량_고반복).isGreaterThan(고중량_한_번);
        }
    }

    @Nested
    class 맨몸_종목은_횟수로_시간_종목은_버틴_시간으로_견준다 {

        @Test
        void 맨몸_종목은_중량을_보지_않는다() {
            assertThat(PersonalRecordScore.of(REPS_ONLY, 세트("0.00", 15, 0))).isEqualByComparingTo("15");
        }

        @Test
        void 시간_종목은_횟수를_보지_않는다() {
            assertThat(PersonalRecordScore.of(DURATION, 세트("0.00", 0, 90))).isEqualByComparingTo("90");
        }
    }

    @Nested
    class 비워_둔_세트는_기록으로_치지_않는다 {

        @Test
        void 중량_종목은_중량과_횟수가_모두_있어야_한다() {
            assertThat(PersonalRecordScore.isRecordable(WEIGHT_AND_REPS, 세트("60.00", 0, 0))).isFalse();
            assertThat(PersonalRecordScore.isRecordable(WEIGHT_AND_REPS, 세트("0.00", 10, 0))).isFalse();
            assertThat(PersonalRecordScore.isRecordable(WEIGHT_AND_REPS, 세트("60.00", 10, 0))).isTrue();
        }

        @Test
        void 맨몸_종목은_횟수만_본다() {
            assertThat(PersonalRecordScore.isRecordable(REPS_ONLY, 세트("0.00", 0, 30))).isFalse();
            assertThat(PersonalRecordScore.isRecordable(REPS_ONLY, 세트("0.00", 12, 0))).isTrue();
        }

        @Test
        void 시간_종목은_버틴_시간만_본다() {
            assertThat(PersonalRecordScore.isRecordable(DURATION, 세트("0.00", 12, 0))).isFalse();
            assertThat(PersonalRecordScore.isRecordable(DURATION, 세트("0.00", 0, 60))).isTrue();
        }
    }
}
