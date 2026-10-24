package com.fitset.recovery.usecase.output;

import com.fitset.exercise.domain.Muscle;
import com.fitset.recovery.domain.MuscleRecovery;
import java.time.Instant;
import java.util.UUID;

public record MuscleRecoveryOutput(
        UUID muscleId,
        String name,
        int recoveryRate,
        Instant readyAt
) {

    public static MuscleRecoveryOutput of(MuscleRecovery recovery, Muscle muscle) {
        return new MuscleRecoveryOutput(muscle.getId(), muscle.getName(), recovery.recoveryRate(), recovery.readyAt());
    }
}
