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
        Routine chestDay = RoutineFixture.routine(owner, "가슴");
        chestDay.addExercise(bench);
        Routine fullBody = RoutineFixture.routine(owner, "전신");
        fullBody.addExercise(bench);
        fullBody.addExercise(squat);

        assertThat(new Routines(List.of(chestDay, fullBody)).exerciseIds()).containsExactlyInAnyOrder(bench, squat);
    }
}
