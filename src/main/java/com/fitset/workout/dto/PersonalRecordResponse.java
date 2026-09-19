package com.fitset.workout.dto;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import java.math.BigDecimal;
import java.util.UUID;

public record PersonalRecordResponse(
        UUID exerciseId,
        ExerciseType exerciseType,
        UUID workoutId,
        BigDecimal weight,
        int reps,
        int duration,
        BigDecimal estimatedOneRepMax,
        BigDecimal oneRepMax
) {

    public static PersonalRecordResponse of(PersonalRecord personalRecord) {
        return new PersonalRecordResponse(
                personalRecord.exerciseId(),
                personalRecord.exerciseType(),
                personalRecord.workoutId(),
                personalRecord.weight(),
                personalRecord.reps(),
                personalRecord.duration(),
                personalRecord.estimatedOneRepMax(),
                personalRecord.oneRepMax());
    }
}
