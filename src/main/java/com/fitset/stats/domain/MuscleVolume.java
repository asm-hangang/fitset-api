package com.fitset.stats.domain;

import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.groupingBy;

import com.fitset.exercise.domain.ExerciseMuscle;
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

    public static List<MuscleVolume> foldAll(List<ExerciseVolume> volumes, List<ExerciseMuscle> muscles) {
        Map<UUID, List<ExerciseMuscle>> musclesByExerciseId =
                muscles.stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
        Map<UUID, MuscleVolume> byMuscleId = new LinkedHashMap<>();
        for (ExerciseVolume volume : volumes) {
            for (ExerciseMuscle muscle : musclesByExerciseId.getOrDefault(volume.exerciseId(), List.of())) {
                byMuscleId.merge(muscle.getMuscleId(), attributedTo(volume, muscle), MuscleVolume::plus);
            }
        }

        return byMuscleId.values().stream()
                .sorted(comparing(MuscleVolume::setCount).reversed().thenComparing(MuscleVolume::muscleId))
                .toList();
    }

    private static MuscleVolume attributedTo(ExerciseVolume volume, ExerciseMuscle muscle) {
        BigDecimal weight = BigDecimal.valueOf(muscle.getRole().getWeight());

        return new MuscleVolume(muscle.getMuscleId(),
                BigDecimal.valueOf(volume.setCount()).multiply(weight),
                volume.volume().multiply(weight));
    }

    private MuscleVolume plus(MuscleVolume other) {
        return new MuscleVolume(muscleId, setCount.add(other.setCount), volume.add(other.volume));
    }
}
