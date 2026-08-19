package com.fitset.exercise.domain;

public enum Grip {
    PRONATED,
    SUPINATED,
    NEUTRAL,
    ROTATING;

    public Grip flipped() {
        if (this == PRONATED) {
            return SUPINATED;
        }
        if (this == SUPINATED) {
            return PRONATED;
        }
        return this;
    }
}
