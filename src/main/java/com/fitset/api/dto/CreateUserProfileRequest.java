package com.fitset.api.dto;

import com.fitset.domain.user.profile.Gender;
import com.fitset.domain.user.profile.Level;
import com.fitset.domain.user.profile.Nickname;
import com.fitset.domain.user.profile.ProfileImageUrl;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.WorkoutGoal;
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

    public Nickname toNickname() {
        return new Nickname(nickname);
    }

    public ProfileImageUrl toProfileImageUrl() {
        return new ProfileImageUrl(profileImageUrl);
    }

    public UserProfile toProfile(UUID userId) {
        return new UserProfile(userId, toNickname(), toProfileImageUrl(), gender, birthDate, height, workoutGoal, level);
    }
}
