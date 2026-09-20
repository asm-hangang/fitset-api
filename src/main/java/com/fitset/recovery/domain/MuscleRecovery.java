package com.fitset.recovery.domain;

import static java.util.Comparator.comparingInt;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 한 부위가 지금 얼마나 회복됐는지. 0 은 감당 한계만큼 자극이 남아 있다는 뜻이고, 100 은 남은 자극이 없다는 뜻이다.
 */
public record MuscleRecovery(
        UUID muscleId,
        int recoveryRate,
        Instant readyAt
) {

    private static final int FULL_RATE = 100;

    // 자극이 감당 한계의 10% 까지 줄면 다시 훈련할 만하다고 본다. readyAt 은 회복도가 이 값에 닿는 시각이다.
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

    private static Instant readyAtOf(MuscleFatigue fatigue, RecoveryCapacity capacity, Instant now) {
        double readySets = capacity.effectiveSets() * (FULL_RATE - READY_RATE) / FULL_RATE;
        if (fatigue.effectiveSets() <= readySets) {
            return null;
        }

        return now.plus(fatigue.halfLife().timeToFall(fatigue.effectiveSets(), readySets));
    }
}
