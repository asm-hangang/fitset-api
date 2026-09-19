package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** 최고 기록 후보가 되는 세트 한 건. 어느 운동의 어느 세트였는지까지 들고 다닌다. */
public record PersonalRecordCandidate(
        UUID setId,
        UUID exerciseId,
        UUID workoutId,
        Instant startedAt,
        BigDecimal weight,
        int reps,
        int duration
) {

    public boolean isSingleRep() {
        return reps == 1;
    }
}
