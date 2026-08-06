package com.fitset.internal.dto;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** @param weightKg 프로필이 아니라 체중 기록의 최신 1건에서 온다. 기록이 없으면 null. */
public record InternalUserProfileResponse(
        BigDecimal heightCm,
        BigDecimal weightKg,
        Gender gender,
        LocalDate birthDate,
        WorkoutGoal goal,
        Level level,
        List<String> avoidBodyParts) {

    public static InternalUserProfileResponse of(
            UserProfile profile, BigDecimal latestWeightKg, List<String> avoidBodyParts) {
        return new InternalUserProfileResponse(
                profile.getHeightCm(),
                latestWeightKg,
                profile.getGender(),
                profile.getBirthDate(),
                profile.getWorkoutGoal(),
                profile.getLevel(),
                avoidBodyParts);
    }
}
