package com.fitset.workout.dto;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import java.math.BigDecimal;
import java.util.UUID;

public record PersonalRecordResponse(
        UUID exerciseId,
        ExerciseType exerciseType,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        BigDecimal oneRepMax
) {

    public static PersonalRecordResponse of(PersonalRecord personalRecord) {
        return new PersonalRecordResponse(
                personalRecord.exerciseId(),
                personalRecord.exerciseType(),
                personalRecord.weight(),
                personalRecord.reps(),
                personalRecord.duration(),
                oneRepMaxOf(personalRecord));
    }

    private static BigDecimal oneRepMaxOf(PersonalRecord personalRecord) {
        return personalRecord.exerciseType() == ExerciseType.WEIGHT_AND_REPS
                ? personalRecord.oneRepMax()
                : null;
    }
}
