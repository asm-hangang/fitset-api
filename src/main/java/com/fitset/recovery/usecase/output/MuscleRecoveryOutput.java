package com.fitset.recovery.usecase.output;

import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.recovery.domain.MuscleRecovery;
import java.time.Instant;
import java.util.UUID;

public record MuscleRecoveryOutput(
        UUID muscleId,
        String name,
        int recoveryRate,
        Instant readyAt
) {

    public static MuscleRecoveryOutput of(MuscleRecovery recovery, MuscleCategory muscle) {
        return new MuscleRecoveryOutput(muscle.getId(), muscle.getName(), recovery.recoveryRate(), recovery.readyAt());
    }
}
