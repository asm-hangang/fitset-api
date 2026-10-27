package com.fitset.admin.user.usecase.output;

import com.fitset.core.domain.user.Gender;
import com.fitset.core.domain.user.Level;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ProfileOutput(
        String nickname,
        String profileImageUrl,
        Gender gender,
        LocalDate birthDate,
        BigDecimal height,
        WorkoutGoal workoutGoal,
        Level level
) {

    public static ProfileOutput of(UserProfile profile) {
        return new ProfileOutput(
                profile.getNickname(),
                profile.getProfileImageUrl(),
                profile.getGender(),
                profile.getBirthDate(),
                profile.getHeight(),
                profile.getWorkoutGoal(),
                profile.getLevel());
    }
}
