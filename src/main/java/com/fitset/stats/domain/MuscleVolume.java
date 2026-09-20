package com.fitset.stats.domain;

import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.groupingBy;

import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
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

    public static List<MuscleVolume> foldAll(List<ExerciseVolume> volumes, List<ExerciseMuscleEntity> muscles) {
        Map<UUID, List<ExerciseMuscleEntity>> musclesByExerciseId =
                muscles.stream().collect(groupingBy(ExerciseMuscleEntity::getExerciseId));
        Map<UUID, MuscleVolume> byMuscleId = new LinkedHashMap<>();
        for (ExerciseVolume volume : volumes) {
            for (ExerciseMuscleEntity muscle : musclesByExerciseId.getOrDefault(volume.exerciseId(), List.of())) {
                byMuscleId.merge(muscle.getMuscleId(), attributedTo(volume, muscle), MuscleVolume::plus);
            }
        }

        return byMuscleId.values().stream()
                .sorted(comparing(MuscleVolume::setCount).reversed().thenComparing(MuscleVolume::muscleId))
                .toList();
    }

    private static MuscleVolume attributedTo(ExerciseVolume volume, ExerciseMuscleEntity muscle) {
        BigDecimal weight = weightOf(muscle.getRole());

        return new MuscleVolume(muscle.getMuscleId(),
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
