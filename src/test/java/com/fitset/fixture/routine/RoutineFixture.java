package com.fitset.fixture.routine;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.dto.RoutineCommitRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoutineFixture {

    private RoutineFixture() {}

    public static Routine chestRoutine(UUID userId, Exercise exercise) {
        return Routine.create(userId, chestRoutineRequest(exercise.getId()));
    }

    public static Routine routineNamed(UUID userId, String name) {
        return Routine.create(userId, new RoutineCommitRequest(name, false, List.of(
                new InnerExerciseRequest(UUID.randomUUID(), List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null))))));
    }

    public static RoutineCommitRequest chestRoutineRequest(UUID exerciseId) {
        return new RoutineCommitRequest("가슴·삼두 루틴 A", false, List.of(
                new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null),
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));
    }
}
