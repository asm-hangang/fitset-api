package com.fitset.core.domain.stats;

import java.time.LocalDate;

public record DailySignup(
        LocalDate date,
        long signupCount
) {
}
