package com.fitset.admin.metrics.domain;

import java.time.LocalDate;

public record DailyCount(
        LocalDate date,
        long count
) {
}
