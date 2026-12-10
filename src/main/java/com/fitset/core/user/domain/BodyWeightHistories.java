package com.fitset.core.user.domain;

import static java.util.Comparator.comparing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public record BodyWeightHistories(List<BodyWeightHistory> values) {

    public BodyWeightHistories {
        values = List.copyOf(values);
    }

    public @Nullable BigDecimal weightAt(Instant instant) {
        return latestMeasuredUntil(instant)
                .or(this::firstMeasured)
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
    }

    private Optional<BodyWeightHistory> latestMeasuredUntil(Instant instant) {
        return values.stream()
                .filter(history -> !history.getMeasuredAt().isAfter(instant))
                .max(comparing(BodyWeightHistory::getMeasuredAt));
    }

    private Optional<BodyWeightHistory> firstMeasured() {
        return values.stream().min(comparing(BodyWeightHistory::getMeasuredAt));
    }
}
