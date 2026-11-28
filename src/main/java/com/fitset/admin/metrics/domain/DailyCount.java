package com.fitset.admin.domain;

import java.time.LocalDate;

public record DailyCount(
        LocalDate date,
        long count
) {
}
