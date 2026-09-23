package com.fitset.workout.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workout.domain.WorkoutExerciseSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ExerciseSetHistoryResponse(
        UUID id,
        Instant createdAt,
        Instant performedAt,
        int sortOrder,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        int rest,
        BigDecimal oneRepMax,
        boolean personalRecord
) {

    public static List<ExerciseSetHistoryResponse> of(
            List<WorkoutExerciseSet> sets,
            List<WorkoutExerciseSet> personalRecords
    ) {
        Set<UUID> personalRecordSetIds = personalRecords.stream()
                .map(WorkoutExerciseSet::getId)
                .collect(toUnmodifiableSet());

        return sets.stream()
                .map(set -> new ExerciseSetHistoryResponse(
                        set.getId(),
                        set.getCreatedAt(),
                        set.getWorkoutExercise().getWorkout().getStartedAt(),
                        set.getSortOrder(),
                        set.getWeight(),
                        set.getReps(),
                        set.getDuration(),
                        set.getRest(),
                        set.getOneRepMax(),
                        personalRecordSetIds.contains(set.getId())))
                .toList();
    }
}
