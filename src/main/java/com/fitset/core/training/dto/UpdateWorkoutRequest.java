package com.fitset.core.training.dto;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UpdateWorkoutRequest(
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<@NotNull ExerciseRequest> exercises) {

    public record ExerciseRequest(@NotNull UUID exerciseId, @NotEmpty @Valid List<@NotNull SetRequest> sets) {}

    public record SetRequest(
            @Nullable BigDecimal weight, @Nullable Integer reps, @Nullable Integer duration, @Nullable Integer rest) {}

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(ExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Workout toWorkout(UUID userId, UUID clientId, List<Exercise> exercises) {
        Workout workout = new Workout(userId, clientId, routineId, startedAt, endedAt, activeDuration);
        Map<UUID, ExerciseType> exerciseTypeById =
                exercises.stream().collect(toMap(Exercise::getId, Exercise::getExerciseType));
        for (ExerciseRequest exercise : this.exercises) {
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

        return workout;
    }
}
