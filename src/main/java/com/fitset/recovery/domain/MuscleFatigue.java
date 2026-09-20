package com.fitset.recovery.domain;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MuscleFatigue(
        UUID muscleId,
        HalfLife halfLife,
        double effectiveSets
) {

    private static final double PRIMARY_WEIGHT = 1;
    private static final double SECONDARY_WEIGHT = 0.5;

    public static List<MuscleFatigue> foldAll(
            List<ExerciseLoad> loads,
            List<ExerciseMuscleEntity> exerciseMuscles,
            List<MuscleEntity> muscles,
            Instant now
    ) {
        Map<UUID, List<ExerciseMuscleEntity>> musclesByExerciseId =
                exerciseMuscles.stream().collect(groupingBy(ExerciseMuscleEntity::getExerciseId));
        Map<UUID, HalfLife> halfLivesByMuscleId = muscles.stream()
                .collect(toMap(MuscleEntity::getId, MuscleFatigue::halfLifeOf));
        Map<UUID, Double> remainingByMuscleId = new HashMap<>();
        for (ExerciseLoad load : loads) {
            for (ExerciseMuscleEntity muscle : musclesByExerciseId.getOrDefault(load.exerciseId(), List.of())) {
                remainingByMuscleId.merge(muscle.getMuscleId(),
                        remainingOf(load, muscle.getRole(), halfLivesByMuscleId.get(muscle.getMuscleId()), now),
                        Double::sum);
            }
        }

        return muscles.stream()
                .map(muscle -> new MuscleFatigue(muscle.getId(), halfLifeOf(muscle),
                        remainingByMuscleId.getOrDefault(muscle.getId(), 0.0)))
                .toList();
    }

    private static HalfLife halfLifeOf(MuscleEntity muscle) {
        return new HalfLife(muscle.getRecoveryHalfLifeHours());
    }

    private static double remainingOf(ExerciseLoad load, MuscleRole role, HalfLife halfLife, Instant now) {
        Duration elapsed = Duration.between(load.endedAt(), now);

        return load.setCount() * weightOf(role) * halfLife.remainingAfter(elapsed);
    }

    private static double weightOf(MuscleRole role) {
        return switch (role) {
            case PRIMARY -> PRIMARY_WEIGHT;
            case SECONDARY -> SECONDARY_WEIGHT;
        };
    }
}
