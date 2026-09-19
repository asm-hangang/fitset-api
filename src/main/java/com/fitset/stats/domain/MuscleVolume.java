package com.fitset.stats.domain;

import static java.util.Comparator.comparing;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleRole;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MuscleVolume(
        UUID muscleId,
        BigDecimal setCount,
        BigDecimal volume
) {

    private static final BigDecimal SECONDARY_WEIGHT = new BigDecimal("0.5");

    public static List<MuscleVolume> foldAll(List<ExerciseVolume> volumes, List<Exercise> exercises) {
        Map<UUID, Exercise> exercisesById = exercises.stream().collect(toMap(Exercise::id, identity()));
        Map<UUID, MuscleVolume> byMuscleId = new LinkedHashMap<>();
        for (ExerciseVolume volume : volumes) {
            for (ExerciseMuscle muscle : exercisesById.get(volume.exerciseId()).muscles()) {
                byMuscleId.merge(muscle.muscleId(), attributedTo(volume, muscle), MuscleVolume::plus);
            }
        }

        return byMuscleId.values().stream()
                .sorted(comparing(MuscleVolume::setCount).reversed().thenComparing(MuscleVolume::muscleId))
                .toList();
    }

    private static MuscleVolume attributedTo(ExerciseVolume volume, ExerciseMuscle muscle) {
        BigDecimal weight = weightOf(muscle.role());

        return new MuscleVolume(muscle.muscleId(),
                BigDecimal.valueOf(volume.setCount()).multiply(weight),
                volume.volume().multiply(weight));
    }

    private static BigDecimal weightOf(MuscleRole role) {
        return switch (role) {
            case PRIMARY -> BigDecimal.ONE;
            case SECONDARY -> SECONDARY_WEIGHT;
        };
    }

    private MuscleVolume plus(MuscleVolume other) {
        return new MuscleVolume(muscleId, setCount.add(other.setCount), volume.add(other.volume));
    }
}
