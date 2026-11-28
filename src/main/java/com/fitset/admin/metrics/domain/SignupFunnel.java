package com.fitset.admin.metrics.domain;

public record SignupFunnel(
        long signupCount,
        long profileCount,
        long workoutUserCount
) {
}
