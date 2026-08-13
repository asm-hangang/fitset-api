package com.fitset.user.profile;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_profile")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false)
    private String nickname;

    @Column(name = "profile_image_url", nullable = false)
    private String profileImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gender gender;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "height_cm", nullable = false, precision = 5, scale = 1)
    private BigDecimal heightCm;

    @Enumerated(EnumType.STRING)
    @Column(name = "workout_goal", nullable = false)
    private WorkoutGoal workoutGoal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    private UserProfile(
            UUID userId,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal heightCm,
            WorkoutGoal workoutGoal,
            Level level
    ) {
        this.userId = requireNonNull(userId);
        this.nickname = requireNonNull(nickname);
        this.profileImageUrl = requireNonNull(profileImageUrl);
        this.gender = requireNonNull(gender);
        this.birthDate = requireNonNull(birthDate);
        this.heightCm = requireNonNull(heightCm);
        this.workoutGoal = requireNonNull(workoutGoal);
        this.level = requireNonNull(level);
    }

    public static UserProfile create(UUID userId, UserProfileRequest request) {
        return new UserProfile(userId, request.nickname(), request.profileImageUrl(), request.gender(),
                request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());
    }

    public void replaceSnapshot(UserProfileRequest request) {
        this.nickname = requireNonNull(request.nickname());
        this.profileImageUrl = requireNonNull(request.profileImageUrl());
        this.gender = requireNonNull(request.gender());
        this.birthDate = requireNonNull(request.birthDate());
        this.heightCm = requireNonNull(request.heightCm());
        this.workoutGoal = requireNonNull(request.workoutGoal());
        this.level = requireNonNull(request.level());
    }

}
