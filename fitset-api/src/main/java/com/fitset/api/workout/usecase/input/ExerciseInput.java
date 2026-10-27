package com.fitset.api.workout.usecase.input;

import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ExerciseInput(
        @NotNull UUID exerciseId,
        @NotEmpty @Valid List<SetInput> sets
) {

    public void addTo(Workout workout) {
        WorkoutExercise added = workout.addExercise(exerciseId);
        sets.forEach(set -> set.addTo(added));
    }
}
