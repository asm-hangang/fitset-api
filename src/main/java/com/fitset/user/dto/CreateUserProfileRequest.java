package com.fitset.user.dto;

import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CreateUserProfileRequest(
        @NotBlank String nickname,
        @NotBlank String profileImageUrl,
        @NotNull Gender gender,
        @NotNull LocalDate birthDate,
        @NotNull BigDecimal height,
        @NotNull @Positive BigDecimal weight,
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level
) {

    public UserProfile toUserProfile(UUID userId) {
        return new UserProfile(
                userId, nickname, profileImageUrl, gender, birthDate, height, workoutGoal, level);
    }

    public BodyWeightHistory toBodyWeightHistory(UUID userId, Instant measuredAt) {
        return new BodyWeightHistory(userId, weight, measuredAt);
    }
}
