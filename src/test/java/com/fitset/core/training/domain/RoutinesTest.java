package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.training.RoutineFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("루틴 목록")
class RoutinesTest {

    @Test
    @DisplayName("여러 루틴의 종목을 겹치지 않게 모은다")
    void collectsDistinctExerciseIds() {
        UUID owner = UUID.randomUUID();
        UUID bench = UUID.randomUUID();
        UUID squat = UUID.randomUUID();
        Routine chestDay = RoutineFixture.routineWithExercises(owner, "가슴", List.of(bench));
        Routine fullBody = RoutineFixture.routineWithExercises(owner, "전신", List.of(bench, squat));

        assertThat(new Routines(List.of(chestDay, fullBody)).exerciseIds()).containsExactlyInAnyOrder(bench, squat);
    }
}
