package com.fitset.admin.dto;

import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.domain.auth.account.SocialUser;
import com.fitset.domain.user.profile.Gender;
import com.fitset.domain.user.profile.Level;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UserDetailResponse(
        UUID id,
        AuthProvider provider,
        String email,
        Instant createdAt,
        @Nullable ProfileResponse profile,
        long workoutCount,
        long feedCount,
        long followerCount,
        long followingCount,
        long reportedCount
) {

    public record ProfileResponse(
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {

        public static ProfileResponse from(UserProfile profile) {
            return new ProfileResponse(
                    profile.getNickname().getValue(),
                    profile.getProfileImageUrl().getValue(),
                    profile.getGender(),
                    profile.getBirthDate(),
                    profile.getHeight(),
                    profile.getWorkoutGoal(),
                    profile.getLevel());
        }
    }

    public static UserDetailResponse of(
            SocialUser user,
            @Nullable UserProfile profile,
            long workoutCount,
            long feedCount,
            long followerCount,
            long followingCount,
            long reportedCount
    ) {
        return new UserDetailResponse(
                user.getId(),
                user.getProvider(),
                user.getEmail(),
                user.getCreatedAt(),
                profile == null ? null : ProfileResponse.from(profile),
                workoutCount,
                feedCount,
                followerCount,
                followingCount,
                reportedCount);
    }
}
