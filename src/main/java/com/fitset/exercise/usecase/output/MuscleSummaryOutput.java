package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MuscleSummaryOutput(
        UUID id,
        String name
) {

    public static List<MuscleSummaryOutput> ofRole(
            List<ExerciseMuscle> exerciseMuscles,
            MuscleRole role,
            Map<UUID, MuscleCategory> muscleById
    ) {
        return exerciseMuscles.stream()
                .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                .map(muscle -> new MuscleSummaryOutput(muscle.getId(), muscle.getName()))
                .toList();
    }
}
