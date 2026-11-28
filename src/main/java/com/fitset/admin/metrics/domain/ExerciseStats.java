package com.fitset.admin.metrics.domain;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summingLong;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleRole;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseStats(List<ExerciseStat> values) {

    private static final Comparator<ExerciseStat> POPULAR_FIRST = Comparator.comparingLong(ExerciseStat::workoutCount)
            .reversed()
            .thenComparing(Comparator.comparingLong(ExerciseStat::setCount).reversed())
            .thenComparing(ExerciseStat::exerciseId);

    public ExerciseStats {
        values = List.copyOf(values);
    }

    public List<ExerciseStat> top(int size) {
        return values.stream().sorted(POPULAR_FIRST).limit(size).toList();
    }

    public long setCount() {
        return values.stream().mapToLong(ExerciseStat::setCount).sum();
    }

    public long performedCount() {
        return values.stream().mapToLong(ExerciseStat::workoutCount).sum();
    }

    public List<UUID> exerciseIds() {
        return values.stream().map(ExerciseStat::exerciseId).toList();
    }

    public Map<UUID, Long> setCountByPrimaryMuscle(ExerciseMuscles exerciseMuscles) {
        return values.stream()
                .flatMap(stat -> exerciseMuscles.muscleIdsOf(stat.exerciseId(), MuscleRole.PRIMARY).stream()
                        .map(muscleId -> Map.entry(muscleId, stat.setCount())))
                .collect(groupingBy(Map.Entry::getKey, summingLong(Map.Entry::getValue)));
    }
}
