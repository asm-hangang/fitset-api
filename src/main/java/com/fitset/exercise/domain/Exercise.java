package com.fitset.exercise.domain;

import java.util.List;
import java.util.UUID;

public record Exercise(
        UUID id,
        String name,
        String thumbnailUrl,
        String videoUrl,
        Difficulty difficulty,
        ExerciseType exerciseType,
        UUID equipmentId,
        List<Instruction> instructions,
        List<ExerciseMuscle> muscles
) {

    public List<UUID> muscleIds() {
        return muscles.stream().map(ExerciseMuscle::muscleId).toList();
    }

    public List<UUID> muscleIdsOf(MuscleRole role) {
        return muscles.stream()
                .filter(muscle -> muscle.role() == role)
                .map(ExerciseMuscle::muscleId)
                .toList();
    }
}
