package com.fitset.user.profile.dto;

import com.fitset.user.profile.domain.Gender;
import com.fitset.user.profile.domain.Level;
import com.fitset.user.profile.domain.UserProfile;
import com.fitset.user.profile.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String nickname,
        String profileImageUrl,
        Gender gender,
        LocalDate birthDate,
        BigDecimal heightCm,
        WorkoutGoal workoutGoal,
        Level level
) {

    public static UserProfileResponse from(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                profile.getGender(),
                profile.getBirthDate(),
                profile.getHeight(),
                profile.getWorkoutGoal(),
                profile.getLevel());
    }
}
