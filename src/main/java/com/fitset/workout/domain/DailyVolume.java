package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyVolume(
        LocalDate date,
        BigDecimal volume
) {
}
