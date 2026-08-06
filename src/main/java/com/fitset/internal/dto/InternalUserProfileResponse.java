package com.fitset.internal.dto;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 내부 API 프로필 응답. 앱 프로필과 달리 닉네임·프로필 이미지는 빼고 추천에 쓰는 값만 담는다.
 *
 * @param weightKg 최신 체중 — 프로필이 아닌 체중 기록에서 온다. 기록이 없으면 null
 * @param avoidBodyParts 기피 부위 근육 slug 배열. 미설정이면 빈 배열
 */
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
