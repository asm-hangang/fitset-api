package com.fitset.user.usecase.output;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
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
