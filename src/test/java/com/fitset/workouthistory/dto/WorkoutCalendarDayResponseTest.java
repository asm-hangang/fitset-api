package com.fitset.workouthistory.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.workouthistory.domain.WorkoutHistory;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutCalendarDayResponseTest {

    private static WorkoutHistory 세션(String startedAt, String endedAt, int activeDuration) {
        return WorkoutHistory.create(
                UUID.randomUUID(), null, Instant.parse(startedAt), Instant.parse(endedAt), activeDuration);
    }

    @Nested
    class 세션을_날짜별로_묶는다 {

        @Test
        void 같은_날_세션은_개수와_시간을_합친다() {
            // given
            List<WorkoutHistory> workoutHistories = List.of(
                    세션("2026-07-03T00:00:00Z", "2026-07-03T01:00:00Z", 3300),
                    세션("2026-07-03T09:00:00Z", "2026-07-03T10:00:00Z", 3600));

            // when
            List<WorkoutCalendarDayResponse> days = WorkoutCalendarDayResponse.from(workoutHistories);

            // then
            assertThat(days).hasSize(1);
            assertThat(days.getFirst().workoutCount()).isEqualTo(2);
            assertThat(days.getFirst().totalActiveDurationSeconds()).isEqualTo(3300 + 3600);
        }

        @Test
        void 날짜_오름차순으로_돌려준다() {
            // given
            List<WorkoutHistory> workoutHistories = List.of(
                    세션("2026-07-05T00:00:00Z", "2026-07-05T01:00:00Z", 3600),
                    세션("2026-07-03T00:00:00Z", "2026-07-03T01:00:00Z", 3600));

            // when & then
            assertThat(WorkoutCalendarDayResponse.from(workoutHistories))
                    .extracting(WorkoutCalendarDayResponse::date)
                    .containsExactly(LocalDate.of(2026, 7, 3), LocalDate.of(2026, 7, 5));
        }

        @Test
        void UTC_로는_전날이어도_KST_날짜로_묶는다() {
            // given — KST 로는 7월 1일 오전 8시에 한 운동
            List<WorkoutHistory> workoutHistories = List.of(
                    세션("2026-06-30T23:00:00Z", "2026-07-01T00:00:00Z", 3600));

            // when & then
            assertThat(WorkoutCalendarDayResponse.from(workoutHistories).getFirst().date())
                    .isEqualTo(LocalDate.of(2026, 7, 1));
        }

        @Test
        void 세션이_없으면_빈_목록이다() {
            assertThat(WorkoutCalendarDayResponse.from(List.of())).isEmpty();
        }
    }
}
