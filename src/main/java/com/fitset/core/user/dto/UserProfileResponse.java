package com.fitset.core.user.dto;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String nickname,
        String profileImageUrl,
        Gender gender,
        LocalDate birthDate,
        BigDecimal height,
        WorkoutGoal workoutGoal,
        Level level
) {

    public static UserProfileResponse from(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                profile.getGender(),
                profile.getBirthDate(),
                profile.getHeight(),
                profile.getWorkoutGoal(),
                profile.getLevel());
    }
}
