package com.fitset.workouttemplate.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record WorkoutTemplate(
        UUID id,
        UUID userId,
        String name,
        boolean aiGenerated,
        Instant updatedAt,
        List<WorkoutExerciseTemplate> exercises
) {

    public int exerciseCount() {
        return exercises.size();
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExerciseTemplate::exerciseId).collect(toUnmodifiableSet());
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
