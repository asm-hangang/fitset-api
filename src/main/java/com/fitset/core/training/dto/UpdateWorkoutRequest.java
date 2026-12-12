package com.fitset.core.training.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercises;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutPeriod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UpdateWorkoutRequest(
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<@NotNull WorkoutExerciseRequest> exercises) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public void applyTo(Workout.Editor editor, Exercises exercises, Instant now) {
        editor.update(
                routineId,
                new WorkoutPeriod(startedAt, endedAt, activeDuration, now),
                WorkoutExerciseRequest.toSpecs(this.exercises, exercises));
    }
}
