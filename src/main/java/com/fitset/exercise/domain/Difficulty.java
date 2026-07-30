package com.fitset.exercise.domain;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Difficulty {

    BEGINNER("beginner"),
    INTERMEDIATE("intermediate"),
    ADVANCED("advanced");

    private final String key;

    Difficulty(String key) {
        this.key = key;
    }

    @JsonValue
    public String getKey() {
        return key;
    }

    public static Difficulty fromKey(String key) {
        for (Difficulty difficulty : values()) {
            if (difficulty.key.equals(key)) {
                return difficulty;
            }
        }
        throw new IllegalArgumentException("알 수 없는 난이도: " + key);
    }
}
