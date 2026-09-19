package com.fitset.workout.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record NewWorkout(
        UUID userId,
        UUID workoutTemplateId,
        Instant startedAt,
        Instant endedAt,
        int activeDuration,
        List<NewWorkoutExercise> exercises
) {

    public NewWorkout {
        validateSession(startedAt, endedAt, activeDuration);
    }

    private static void validateSession(Instant startedAt, Instant endedAt, int activeDuration) {
        if (endedAt.isBefore(startedAt)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        if (activeDuration > Duration.between(startedAt, endedAt).toSeconds()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(NewWorkoutExercise::exerciseId).collect(toUnmodifiableSet());
    }

    public record NewWorkoutExercise(
            UUID exerciseId,
            List<NewWorkoutSet> sets
    ) {
    }

    public record NewWorkoutSet(
            BigDecimal weight,
            Integer reps,
            Integer duration,
            int rest
    ) {
    }
}
