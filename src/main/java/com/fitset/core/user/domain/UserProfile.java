package com.fitset.core.user.domain;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(
        name = "user_profile",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_profile_nickname", columnNames = "nickname"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Embedded
    private Nickname nickname;

    @Embedded
    private ProfileImageUrl profileImageUrl;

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

    private static final int MINIMUM_AGE = 14;
    private static final int MAXIMUM_AGE = 120;
    private static final BigDecimal MIN_HEIGHT = new BigDecimal("100.0");
    private static final BigDecimal MAX_HEIGHT = new BigDecimal("250.0");

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    @ColumnDefault("0")
    @Column(name = "follower_count", nullable = false, insertable = false, updatable = false)
    private long followerCount;

    public UserProfile(
            UUID userId,
            Nickname nickname,
            ProfileImageUrl profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level) {
        verifyAge(birthDate);
        verifyHeight(height);
        this.userId = userId;
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.height = height;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }

    public void updateProfile(
            Nickname nickname,
            ProfileImageUrl profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level) {
        verifyAge(birthDate);
        verifyHeight(height);
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.height = height;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }

    private static void verifyAge(LocalDate birthDate) {
        int age = Period.between(birthDate, LocalDate.now()).getYears();
        if (age < MINIMUM_AGE) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_UNDER_AGE);
        }
        if (age > MAXIMUM_AGE) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyHeight(BigDecimal height) {
        if (height.compareTo(MIN_HEIGHT) < 0 || height.compareTo(MAX_HEIGHT) > 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
