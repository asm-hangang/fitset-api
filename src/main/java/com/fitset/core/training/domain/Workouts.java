package com.fitset.core.training.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record Workouts(List<Workout> values) {

    public Workouts {
        values = List.copyOf(values);
    }

    public Set<UUID> exerciseIds() {
        return values.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
