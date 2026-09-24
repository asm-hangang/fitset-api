package com.fitset.workout.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.ExerciseRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseRecordResponse(
        UUID exerciseId,
        String exerciseName,
        BigDecimal maxWeight,
        BigDecimal maxOneRepMax,
        Integer maxReps,
        Integer maxDuration,
        BigDecimal totalVolume,
        int setCount,
        Instant lastPerformedAt
) {

    public static List<ExerciseRecordResponse> ofAll(List<ExerciseRecord> records, List<Exercise> exercises) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return records.stream()
                .map(record -> new ExerciseRecordResponse(
                        record.exerciseId(),
                        exerciseById.get(record.exerciseId()).getName(),
                        record.maxWeight(),
                        record.maxOneRepMax(),
                        record.maxReps(),
                        record.maxDuration(),
                        record.totalVolume(),
                        record.setCount(),
                        record.lastPerformedAt()))
                .toList();
    }
}
