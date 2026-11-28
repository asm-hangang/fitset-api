package com.fitset.core.training.domain;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MuscleFatigue(UUID muscleId, HalfLife halfLife, double effectiveSets) {

    public static List<MuscleFatigue> foldAll(
            List<ExerciseLoad> loads, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles, Instant now) {
        Map<UUID, HalfLife> halfLivesByMuscleId =
                muscles.stream().collect(toMap(MuscleCategory::getId, MuscleFatigue::halfLifeOf));
        Map<UUID, Double> remainingByMuscleId = new HashMap<>();
        for (ExerciseLoad load : loads) {
            for (ExerciseMuscle muscle : exerciseMuscles.ofExercise(load.exerciseId())) {
                remainingByMuscleId.merge(
                        muscle.getMuscleId(),
                        remainingOf(
                                load,
                                muscle.getRole(),
                                requireNonNull(halfLivesByMuscleId.get(muscle.getMuscleId())),
                                now),
                        Double::sum);
            }
        }

        return muscles.stream()
                .map(muscle -> new MuscleFatigue(
                        muscle.getId(), halfLifeOf(muscle), remainingByMuscleId.getOrDefault(muscle.getId(), 0.0)))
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
