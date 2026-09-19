package com.fitset.exercise.domain;

import java.util.UUID;

public record ExerciseMuscle(
        UUID id,
        UUID muscleId,
        MuscleRole role
) {
}
