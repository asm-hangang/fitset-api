package com.fitset.exercise.domain;

public enum ExerciseType {
    /** 무게 × 횟수 (예: 벤치프레스, 밴드 컬) */
    WEIGHT_AND_REPS,

    /** 횟수만 (예: 푸쉬업, 풀업) */
    REPS_ONLY,

    /** 시간 (예: 플랭크, 트레드밀) */
    DURATION
}
