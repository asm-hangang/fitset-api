package com.fitset.user.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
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
public class UserProfileEntity extends BaseEntity {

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

    @Column(name = "height", nullable = false, precision = 5, scale = 1)
    private BigDecimal height;

    @Enumerated(EnumType.STRING)
    @Column(name = "workout_goal", nullable = false)
    private WorkoutGoal workoutGoal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    public UserProfileEntity(
            UUID userId,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {
        this.userId = userId;
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.height = height;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }

    public void apply(
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.height = height;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }
}
