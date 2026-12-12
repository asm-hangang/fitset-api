package com.fitset.core.user.dto;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.ProfileImageUrl;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.WorkoutGoal;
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
        @NotNull Level level) {

    public Nickname toNickname() {
        return new Nickname(nickname);
    }

    private ProfileImageUrl toProfileImageUrl() {
        return new ProfileImageUrl(profileImageUrl);
    }

    public UserProfile toProfile(UUID userId, Nickname nickname, LocalDate today) {
        return new UserProfile(
                userId,
                new UserProfile.Details(nickname, toProfileImageUrl(), gender, birthDate, height, workoutGoal, level),
                today);
    }
}
