package com.fitset.stats.domain;

import com.fitset.exercise.domain.Exercise;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WorkoutStats(
        StatsPeriod period,
        int workoutCount,
        int totalActiveDuration,
        int totalSetCount,
        int totalReps,
        BigDecimal totalVolume,
        List<MuscleVolume> muscleDistribution
) {

    public static WorkoutStats of(
            StatsPeriod period,
            WorkoutTotal total,
            List<ExerciseVolume> volumes,
            List<Exercise> exercises
    ) {
        return new WorkoutStats(
                period,
                total.workoutCount(),
                total.totalActiveDuration(),
                volumes.stream().mapToInt(ExerciseVolume::setCount).sum(),
                volumes.stream().mapToInt(ExerciseVolume::reps).sum(),
                volumes.stream().map(ExerciseVolume::volume).reduce(BigDecimal.ZERO, BigDecimal::add),
                MuscleVolume.foldAll(volumes, exercises));
    }

    public List<UUID> muscleIds() {
        return muscleDistribution.stream().map(MuscleVolume::muscleId).toList();
    }
}
