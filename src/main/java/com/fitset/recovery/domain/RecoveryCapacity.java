package com.fitset.recovery.domain;

import com.fitset.user.domain.Level;

/**
 * 회복도가 0 이 되는 기준선 — 한 부위가 한 번에 감당하는 유효 세트 수. 숙련도가 높을수록 더 받아 낸다.
 */
public final class RecoveryCapacity {

    private static final double BEGINNER_SETS = 10;
    private static final double INTERMEDIATE_SETS = 14;
    private static final double ADVANCED_SETS = 18;

    private RecoveryCapacity() {}

    public static double of(Level level) {
        return switch (level) {
            case BEGINNER -> BEGINNER_SETS;
            case INTERMEDIATE -> INTERMEDIATE_SETS;
            case ADVANCED -> ADVANCED_SETS;
        };
    }
}
