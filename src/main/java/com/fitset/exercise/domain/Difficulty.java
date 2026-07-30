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
}
