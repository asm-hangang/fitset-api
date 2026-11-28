package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 시간 구간")
class WorkoutDurationRangeTest {

    private final List<WorkoutDurationCount> durations = List.of(
            new WorkoutDurationCount(1, 2),
            new WorkoutDurationCount(2, 3),
            new WorkoutDurationCount(8, 1),
            new WorkoutDurationCount(9, 4),
            new WorkoutDurationCount(15, 6));

    @Nested
    @DisplayName("구간의 기록 수를 셀 때")
    class CountIn {

        @Test
        @DisplayName("아래 경계는 넣고 위 경계는 다음 구간으로 넘긴다")
        void includesLowerBoundOnly() {
            assertThat(WorkoutDurationRange.UNDER_20_MINUTES.countIn(durations)).isEqualTo(2);
            assertThat(WorkoutDurationRange.UNDER_40_MINUTES.countIn(durations)).isEqualTo(3);
            assertThat(WorkoutDurationRange.UNDER_90_MINUTES.countIn(durations)).isEqualTo(1);
        }

        @Test
        @DisplayName("마지막 구간은 위 경계 없이 모두 센다")
        void lastRangeHasNoUpperBound() {
            assertThat(WorkoutDurationRange.OVER_90_MINUTES.countIn(durations)).isEqualTo(10);
        }
    }
}
