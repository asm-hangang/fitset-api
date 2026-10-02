package com.fitset.stats.domain;

import java.time.LocalDate;

public record DailySignup(
        LocalDate date,
        long signupCount
) {
}
