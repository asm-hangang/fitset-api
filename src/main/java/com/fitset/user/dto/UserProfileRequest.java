package com.fitset.user.dto;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record UserProfileRequest(
        @NotBlank String nickname,
        @NotBlank String profileImageUrl,
        @NotNull Gender gender,
        @NotNull LocalDate birthDate,
        @NotNull BigDecimal heightCm,
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level
) {
}
