package com.fitset.workout.domain;

import com.fitset.exercise.domain.ExerciseType;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** 종목 유형마다 다른 '더 나은 기록'의 기준을 하나의 비교 가능한 수로 옮긴다. */
public final class PersonalRecordScore {

    private static final int EPLEY_REP_BASE = 30;
    private static final BigDecimal EPLEY_DIVISOR = BigDecimal.valueOf(EPLEY_REP_BASE);
    private static final int SCALE = 2;

    private PersonalRecordScore() {}

    public static BigDecimal of(ExerciseType exerciseType, PersonalRecordCandidate candidate) {
        return switch (exerciseType) {
            case WEIGHT_AND_REPS -> estimatedOneRepMax(candidate.weight(), candidate.reps());
            case REPS_ONLY -> BigDecimal.valueOf(candidate.reps());
            case DURATION -> BigDecimal.valueOf(candidate.duration());
        };
    }

    /** 비워 둔 세트는 기록으로 치지 않는다. */
    public static boolean isRecordable(ExerciseType exerciseType, PersonalRecordCandidate candidate) {
        return switch (exerciseType) {
            case WEIGHT_AND_REPS -> candidate.weight().signum() > 0 && candidate.reps() > 0;
            case REPS_ONLY -> candidate.reps() > 0;
            case DURATION -> candidate.duration() > 0;
        };
    }

    // Epley 공식 weight x (1 + reps / 30). 나눗셈을 끝으로 미뤄 중간 반올림 오차를 남기지 않는다.
    // 1회는 환산할 게 없다 - 공식을 그대로 태우면 들지도 않은 무게가 기록에 남는다.
    public static BigDecimal estimatedOneRepMax(BigDecimal weight, int reps) {
        if (reps <= 1) {
            return weight.setScale(SCALE, RoundingMode.HALF_UP);
        }

        return weight.multiply(BigDecimal.valueOf(EPLEY_REP_BASE + reps))
                .divide(EPLEY_DIVISOR, SCALE, RoundingMode.HALF_UP);
    }
}
