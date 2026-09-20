package com.fitset.recovery.domain;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 한 부위에 아직 남아 있는 자극량. 세트 수를 역할로 나눠 갖고, 운동이 끝난 뒤 지난 시간만큼 반감기로 줄인 값이다.
 */
public record MuscleFatigue(
        UUID muscleId,
        HalfLife halfLife,
        double effectiveSets
) {

    private static final double PRIMARY_WEIGHT = 1;
    private static final double SECONDARY_WEIGHT = 0.5;

    public static List<MuscleFatigue> foldAll(
            List<ExerciseLoad> loads,
            List<Exercise> exercises,
            List<Muscle> muscles,
            Instant now
    ) {
        Map<UUID, Exercise> exercisesById = exercises.stream().collect(toMap(Exercise::id, identity()));
        Map<UUID, HalfLife> halfLivesByMuscleId = muscles.stream()
                .collect(toMap(Muscle::id, MuscleFatigue::halfLifeOf));
        Map<UUID, Double> remainingByMuscleId = new HashMap<>();
        for (ExerciseLoad load : loads) {
            for (ExerciseMuscle muscle : exercisesById.get(load.exerciseId()).muscles()) {
                remainingByMuscleId.merge(muscle.muscleId(),
                        remainingOf(load, muscle.role(), halfLivesByMuscleId.get(muscle.muscleId()), now),
                        Double::sum);
            }
        }

        // 자극이 없었던 부위도 회복 상태를 말해야 하므로 전 부위를 그대로 돌려준다.
        return muscles.stream()
                .map(muscle -> new MuscleFatigue(muscle.id(), halfLifeOf(muscle),
                        remainingByMuscleId.getOrDefault(muscle.id(), 0.0)))
                .toList();
    }

    private static HalfLife halfLifeOf(Muscle muscle) {
        return new HalfLife(muscle.recoveryHalfLifeHours());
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
