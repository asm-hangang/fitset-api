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

public record UpdateUserProfileRequest(
        @NotBlank String nickname,
        @NotBlank String profileImageUrl,
        @NotNull Gender gender,
        @NotNull LocalDate birthDate,
        @NotNull BigDecimal height,
        @NotNull WorkoutGoal workoutGoal,
        @NotNull Level level) {

    public Nickname toNickname() {
        return new Nickname(nickname);
    }

    private ProfileImageUrl toProfileImageUrl() {
        return new ProfileImageUrl(profileImageUrl);
    }

    public UserProfile.Details toDetails(Nickname nickname) {
        return new UserProfile.Details(nickname, toProfileImageUrl(), gender, birthDate, height, workoutGoal, level);
    }
}
