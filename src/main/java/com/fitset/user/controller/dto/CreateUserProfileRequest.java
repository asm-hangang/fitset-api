package com.fitset.user.controller.dto;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.usecase.CreateProfileUseCase;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateUserProfileRequest(
        @NotBlank String nickname,
        @NotBlank String profileImageUrl,
        @NotNull Gender gender,
        @NotNull LocalDate birthDate,
        @NotNull BigDecimal height,
        @NotNull BigDecimal weight,
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level
) {

    public CreateProfileUseCase.Input toInput(UUID loginUserId) {
        return new CreateProfileUseCase.Input(
                loginUserId, nickname, profileImageUrl, gender, birthDate, height, weight, workoutGoal, level);
    }
}
