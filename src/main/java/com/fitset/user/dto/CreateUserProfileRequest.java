package com.fitset.user.dto;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.domain.WorkoutGoal;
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
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level
) {

    public NewUserProfile toNewUserProfile(UUID userId) {
        return new NewUserProfile(
                userId, nickname, profileImageUrl, gender, birthDate, height, workoutGoal, level);
    }
}
