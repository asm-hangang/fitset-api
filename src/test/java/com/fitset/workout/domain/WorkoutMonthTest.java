package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutMonthTest {

    @Nested
    class 한_달의_경계는_KST_로_끊는다 {

        @Test
        void 시작은_KST_1일_0시이고_UTC_로는_전달_마지막날_15시다() {
            assertThat(new WorkoutMonth("2026-07").startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        void 끝은_다음달_KST_1일_0시_직전까지다() {
            assertThat(new WorkoutMonth("2026-07").endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        void 해를_넘겨도_다음해_1월로_이어진다() {
            assertThat(new WorkoutMonth("2026-12").endExclusive()).isEqualTo(Instant.parse("2026-12-31T15:00:00Z"));
        }
    }

    @Nested
    class 시각이_KST_로_며칠인지_말한다 {

        @Test
        void UTC_로는_전날_밤이어도_KST_로는_다음날이다() {
            assertThat(WorkoutMonth.dateAt(Instant.parse("2026-06-30T23:00:00Z"))).isEqualTo(LocalDate.of(2026, 7, 1));
        }

        @Test
        void 같은_날_낮이면_그대로다() {
            assertThat(WorkoutMonth.dateAt(Instant.parse("2026-07-03T09:00:00Z"))).isEqualTo(LocalDate.of(2026, 7, 3));
        }
    }

    @Nested
    class 잘못된_달_표기는_받지_않는다 {

        @Test
        void 형식이_어긋나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutMonth("2026년 7월"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 값이_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutMonth((String) null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
