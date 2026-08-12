package com.fitset.fixture.routine;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercisePlan;
import com.fitset.routine.domain.RoutineSetPlan;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoutineFixture {

    private RoutineFixture() {}

    public static Routine chestRoutine(UUID userId, Exercise exercise) {
        return Routine.create(userId, "가슴·삼두 루틴 A", false, List.of(
                new RoutineExercisePlan(exercise.getId(), List.of(
                        new RoutineSetPlan(new BigDecimal("60.00"), 10, null),
                        new RoutineSetPlan(new BigDecimal("60.00"), 10, null)))));
    }
}
