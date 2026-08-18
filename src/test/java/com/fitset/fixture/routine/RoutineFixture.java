package com.fitset.fixture.routine;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.dto.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.dto.RoutineCommitRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoutineFixture {

    private RoutineFixture() {}

    public static Routine chestRoutine(UUID userId, Exercise exercise) {
        return routine(userId, "가슴·삼두 루틴 A", exercise.getId(), 2);
    }

    public static Routine routineNamed(UUID userId, String name) {
        return routine(userId, name, UUID.randomUUID(), 1);
    }

    private static Routine routine(UUID userId, String name, UUID exerciseId, int setCount) {
        Routine routine = Routine.create(userId, name, false);
        RoutineExercise exercise = routine.addExercise(exerciseId);
        for (int i = 0; i < setCount; i++) {
            exercise.addSet(new BigDecimal("60.00"), 10, 0);
        }
        return routine;
    }

    public static RoutineCommitRequest chestRoutineRequest(UUID exerciseId) {
        return new RoutineCommitRequest("가슴·삼두 루틴 A", false, List.of(
                new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null),
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));
    }
}
