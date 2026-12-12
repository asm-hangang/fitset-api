package com.fitset.core.training.dto;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutExerciseRequest(@NotNull UUID exerciseId, @NotEmpty @Valid List<@NotNull SetRequest> sets) {

    public record SetRequest(
            @Nullable BigDecimal weight, @Nullable Integer reps, @Nullable Integer duration, @Nullable Integer rest) {}

    static void addTo(Workout workout, List<WorkoutExerciseRequest> entries, List<Exercise> exercises) {
        Map<UUID, ExerciseType> exerciseTypeById =
                exercises.stream().collect(toMap(Exercise::getId, Exercise::getExerciseType));
        for (WorkoutExerciseRequest exercise : entries) {
            ExerciseType exerciseType = requireNonNull(exerciseTypeById.get(exercise.exerciseId()));
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets()
                    .forEach(set -> added.addSet(
                            exerciseType,
                            set.weight(),
                            set.reps(),
                            set.duration(),
                            set.rest() == null ? 0 : set.rest()));
        }
    }
}
