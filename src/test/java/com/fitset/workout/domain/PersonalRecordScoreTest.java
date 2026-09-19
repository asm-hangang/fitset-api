package com.fitset.workout.domain;

import static com.fitset.exercise.domain.ExerciseType.DURATION;
import static com.fitset.exercise.domain.ExerciseType.REPS_ONLY;
import static com.fitset.exercise.domain.ExerciseType.WEIGHT_AND_REPS;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PersonalRecordScoreTest {

    @Nested
    class 중량_종목은_추정_1RM_으로_견준다 {

        @Test
        void 여러_번_들었으면_Epley_공식으로_환산한다() {
            assertThat(PersonalRecordScore.of(WEIGHT_AND_REPS, new BigDecimal("80.00"), 10, 0))
                    .isEqualByComparingTo("106.67");
        }

        @Test
        void 한_번_들었으면_그_중량_그대로다() {
            assertThat(PersonalRecordScore.of(WEIGHT_AND_REPS, new BigDecimal("100.00"), 1, 0))
                    .isEqualByComparingTo("100.00");
        }

        @Test
        void 반복이_많으면_더_가벼운_중량이_더_높은_기록이_된다() {
            BigDecimal 저중량_고반복 = PersonalRecordScore.of(WEIGHT_AND_REPS, new BigDecimal("80.00"), 10, 0);
            BigDecimal 고중량_한_번 = PersonalRecordScore.of(WEIGHT_AND_REPS, new BigDecimal("100.00"), 1, 0);

            assertThat(저중량_고반복).isGreaterThan(고중량_한_번);
        }
    }

    @Nested
    class 맨몸_종목은_횟수로_시간_종목은_버틴_시간으로_견준다 {

        @Test
        void 맨몸_종목은_중량을_보지_않는다() {
            assertThat(PersonalRecordScore.of(REPS_ONLY, BigDecimal.ZERO, 15, 0))
                    .isEqualByComparingTo("15");
        }

        @Test
        void 시간_종목은_횟수를_보지_않는다() {
            assertThat(PersonalRecordScore.of(DURATION, BigDecimal.ZERO, 0, 90))
                    .isEqualByComparingTo("90");
        }
    }

    @Nested
    class 비워_둔_세트는_0_점이라_기록으로_잡히지_않는다 {

        @Test
        void 중량_종목은_중량이_없으면_0() {
            assertThat(PersonalRecordScore.of(WEIGHT_AND_REPS, BigDecimal.ZERO, 10, 0)).isZero();
        }

        @Test
        void 맨몸_종목은_횟수가_없으면_0() {
            assertThat(PersonalRecordScore.of(REPS_ONLY, BigDecimal.ZERO, 0, 30)).isZero();
        }

        @Test
        void 시간_종목은_버틴_시간이_없으면_0() {
            assertThat(PersonalRecordScore.of(DURATION, BigDecimal.ZERO, 12, 0)).isZero();
        }
    }
}
