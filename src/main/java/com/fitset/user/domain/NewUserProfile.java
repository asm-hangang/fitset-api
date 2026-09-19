package com.fitset.user.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record NewUserProfile(
        UUID userId,
        String nickname,
        String profileImageUrl,
        Gender gender,
        LocalDate birthDate,
        BigDecimal height,
        WorkoutGoal workoutGoal,
        Level level
) {
}
