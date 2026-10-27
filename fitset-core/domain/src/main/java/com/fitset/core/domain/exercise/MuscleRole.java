package com.fitset.core.domain.exercise;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MuscleRole {
    PRIMARY(1),
    SECONDARY(0.5);

    private final double weight;
}
