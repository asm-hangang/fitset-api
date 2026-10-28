package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.YearMonth;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutMonthTest {

    @Nested
    class 한_달은_한국_시간_1일_0시부터_다음_달_1일_0시_전까지다 {

        @Test
        void 시작은_그달_1일_0시_KST_다() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 7));

            assertThat(month.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        void 끝은_다음_달_1일_0시_KST_다() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 7));

            assertThat(month.endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        void 십이월의_끝은_다음_해_1월_1일이다() {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.of(2026, 12));

            assertThat(month.endExclusive()).isEqualTo(Instant.parse("2026-12-31T15:00:00Z"));
        }
    }
}
