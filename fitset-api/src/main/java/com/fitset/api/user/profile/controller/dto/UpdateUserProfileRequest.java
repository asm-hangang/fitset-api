package com.fitset.api.user.profile.controller.dto;

import com.fitset.api.user.profile.UpdateProfileUseCase;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateUserProfileRequest(
        @NotBlank String nickname,
        @NotBlank String profileImageUrl,
        @NotNull Gender gender,
        @NotNull LocalDate birthDate,
        @NotNull BigDecimal height,
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level
) {

    public UpdateProfileUseCase.Input toInput(UUID loginUserId) {
        return new UpdateProfileUseCase.Input(
                loginUserId, nickname, profileImageUrl, gender, birthDate, height, workoutGoal, level);
    }
}
