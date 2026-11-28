package com.fitset.core.training.domain;

import com.fitset.core.user.domain.Level;

public record RecoveryCapacity(double effectiveSets) {

    private static final double BEGINNER_SETS = 10;
    private static final double INTERMEDIATE_SETS = 14;
    private static final double ADVANCED_SETS = 18;

    public static RecoveryCapacity of(Level level) {
        return new RecoveryCapacity(
                switch (level) {
                    case BEGINNER -> BEGINNER_SETS;
                    case INTERMEDIATE -> INTERMEDIATE_SETS;
                    case ADVANCED -> ADVANCED_SETS;
                });
    }

    public double usedRatioBy(double fatigue) {
        return Math.min(1, fatigue / effectiveSets);
    }
}
