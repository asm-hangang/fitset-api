package com.fitset.recovery.domain;

import com.fitset.user.domain.Level;

/**
 * 회복도가 0 이 되는 기준선 — 한 부위가 한 번에 감당하는 유효 세트 수. 숙련도가 높을수록 더 받아 낸다.
 */
public record RecoveryCapacity(double effectiveSets) {

    private static final double BEGINNER_SETS = 10;
    private static final double INTERMEDIATE_SETS = 14;
    private static final double ADVANCED_SETS = 18;

    public static RecoveryCapacity of(Level level) {
        return new RecoveryCapacity(switch (level) {
            case BEGINNER -> BEGINNER_SETS;
            case INTERMEDIATE -> INTERMEDIATE_SETS;
            case ADVANCED -> ADVANCED_SETS;
        });
    }

    // 한계를 넘겨 친 날도 1 을 넘지 않는다. 회복도가 0 아래로 내려가지 않는 것은 여기서 끝난다.
    public double usedRatioBy(double fatigue) {
        return Math.min(1, fatigue / effectiveSets);
    }
}
