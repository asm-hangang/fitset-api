package com.fitset.core.training.domain;

import com.fitset.core.exercise.domain.MuscleCategory;
import java.time.Instant;
import java.util.Collection;

public record RecoveryWindow(Instant from, Instant to) {

    private static final int SPAN_PER_HALF_LIFE = 8;

    public static RecoveryWindow of(Collection<MuscleCategory> muscles, Instant now) {
        HalfLife slowest = new HalfLife(muscles.stream()
                .mapToInt(MuscleCategory::getRecoveryHalfLifeHours)
                .max()
                .orElse(0));

        return new RecoveryWindow(now.minus(slowest.duration().multipliedBy(SPAN_PER_HALF_LIFE)), now);
    }
}
