package com.fitset.api.routine.usecase.input;

import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ExerciseInput(
        @NotNull UUID exerciseId,
        @NotEmpty @Valid List<SetInput> sets
) {

    public void addTo(Routine routine) {
        RoutineExercise added = routine.addExercise(exerciseId);
        sets.forEach(set -> set.addTo(added));
    }
}
