package com.fitset.workout.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record Workout(
        UUID id,
        UUID userId,
        UUID workoutTemplateId,
        Instant startedAt,
        Instant endedAt,
        int activeDuration,
        List<WorkoutExercise> exercises
) {

    public int pause() {
        return (int) Duration.between(startedAt, endedAt).toSeconds() - activeDuration;
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExercise::exerciseId).collect(toUnmodifiableSet());
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}
