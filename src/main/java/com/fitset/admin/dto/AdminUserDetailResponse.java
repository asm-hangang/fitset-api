package com.fitset.admin.dto;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record AdminUserDetailResponse(
        UUID id,
        AuthProvider provider,
        String email,
        Instant createdAt,
        InnerProfileResponse profile,
        long workoutCount,
        long feedCount,
        long followerCount,
        long followingCount,
        long reportedCount
) {

    public static AdminUserDetailResponse of(
            SocialUser user,
            Optional<UserProfile> profile,
            long workoutCount,
            long feedCount,
            long followerCount,
            long followingCount,
            long reportedCount
    ) {
        return new AdminUserDetailResponse(
                user.getId(),
                user.getProvider(),
                user.getEmail(),
                user.getCreatedAt(),
                profile.map(InnerProfileResponse::of).orElse(null),
                workoutCount,
                feedCount,
                followerCount,
                followingCount,
                reportedCount);
    }

    public record InnerProfileResponse(
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {

        public static InnerProfileResponse of(UserProfile profile) {
            return new InnerProfileResponse(
                    profile.getNickname(),
                    profile.getProfileImageUrl(),
                    profile.getGender(),
                    profile.getBirthDate(),
                    profile.getHeight(),
                    profile.getWorkoutGoal(),
                    profile.getLevel());
        }
    }
}
