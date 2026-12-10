package com.fitset.core.training.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record Routines(List<Routine> values) {

    public Routines {
        values = List.copyOf(values);
    }

    public List<UUID> ids() {
        return values.stream().map(Routine::getId).toList();
    }

    public Set<UUID> exerciseIds() {
        return values.stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
