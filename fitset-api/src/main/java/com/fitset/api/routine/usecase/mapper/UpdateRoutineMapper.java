package com.fitset.api.routine.usecase.mapper;

import com.fitset.api.routine.usecase.UpdateRoutineUseCase.Input;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineExercise;
import java.math.BigDecimal;
import java.util.UUID;

public final class UpdateRoutineMapper {

    private UpdateRoutineMapper() {
    }

    public static Routine toRoutine(Input input, UUID userId, UUID clientId) {
        Routine routine = new Routine(userId, clientId, input.name(), input.aiGenerated());
        for (Input.Exercise exercise : input.exercises()) {
            RoutineExercise added = routine.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                    set.targetReps() == null ? 0 : set.targetReps(),
                    set.targetDuration() == null ? 0 : set.targetDuration()));
        }

        return routine;
    }
}
