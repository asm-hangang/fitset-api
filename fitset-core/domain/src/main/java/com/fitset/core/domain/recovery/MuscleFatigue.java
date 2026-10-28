package com.fitset.core.domain.recovery;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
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

    public static List<MuscleFatigue> foldAll(
            List<ExerciseLoad> loads,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            Instant now
    ) {
        Map<UUID, List<ExerciseMuscle>> musclesByExerciseId =
                exerciseMuscles.stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
        Map<UUID, HalfLife> halfLivesByMuscleId = muscles.stream()
                .collect(toMap(MuscleCategory::getId, MuscleFatigue::halfLifeOf));
        Map<UUID, Double> remainingByMuscleId = new HashMap<>();
        for (ExerciseLoad load : loads) {
            for (ExerciseMuscle muscle : musclesByExerciseId.getOrDefault(load.exerciseId(), List.of())) {
                remainingByMuscleId.merge(muscle.getMuscleId(),
                        remainingOf(load, muscle.getRole(), requireNonNull(halfLivesByMuscleId.get(muscle.getMuscleId())), now),
                        Double::sum);
            }
        }

        return muscles.stream()
                .map(muscle -> new MuscleFatigue(muscle.getId(), halfLifeOf(muscle),
                        remainingByMuscleId.getOrDefault(muscle.getId(), 0.0)))
                .toList();
    }

    private static HalfLife halfLifeOf(MuscleCategory muscle) {
        return new HalfLife(muscle.getRecoveryHalfLifeHours());
    }

    private static double remainingOf(ExerciseLoad load, MuscleRole role, HalfLife halfLife, Instant now) {
        Duration elapsed = Duration.between(load.endedAt(), now);

        return load.setCount() * role.getWeight() * halfLife.remainingAfter(elapsed);
    }
}
