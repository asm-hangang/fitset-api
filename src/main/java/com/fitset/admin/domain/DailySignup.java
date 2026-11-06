package com.fitset.admin.domain;

import java.time.LocalDate;

public record DailySignup(
        LocalDate date,
        long signupCount
) {
}
