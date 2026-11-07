package com.fitset.domain.training.recovery;

import static java.util.Comparator.comparingInt;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record MuscleRecovery(
        UUID muscleId,
        int recoveryRate,
        @Nullable Instant readyAt
) {

    private static final int FULL_RATE = 100;
    private static final int READY_RATE = 90;

    public static List<MuscleRecovery> ofAll(
            List<MuscleFatigue> fatigues,
            RecoveryCapacity capacity,
            Instant now
    ) {
        return fatigues.stream()
                .map(fatigue -> of(fatigue, capacity, now))
                .sorted(comparingInt(MuscleRecovery::recoveryRate).thenComparing(MuscleRecovery::muscleId))
                .toList();
    }

    private static MuscleRecovery of(MuscleFatigue fatigue, RecoveryCapacity capacity, Instant now) {
        double used = capacity.usedRatioBy(fatigue.effectiveSets());

        return new MuscleRecovery(fatigue.muscleId(),
                (int) Math.round(FULL_RATE * (1 - used)),
                readyAtOf(fatigue, capacity, now));
    }

    private static @Nullable Instant readyAtOf(MuscleFatigue fatigue, RecoveryCapacity capacity, Instant now) {
        double readySets = capacity.effectiveSets() * (FULL_RATE - READY_RATE) / FULL_RATE;
        if (fatigue.effectiveSets() <= readySets) {
            return null;
        }

        return now.plus(fatigue.halfLife().timeToFall(fatigue.effectiveSets(), readySets));
    }
}
