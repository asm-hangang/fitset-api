package com.fitset.user.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "user_profile")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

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
            Level level) {
        this.userId = userId;
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.heightCm = heightCm;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }

    public static UserProfile create(
            UUID userId,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal heightCm,
            WorkoutGoal workoutGoal,
            Level level) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        validateRequired(nickname, profileImageUrl, gender, birthDate, heightCm, workoutGoal, level);
        return new UserProfile(userId, nickname, profileImageUrl, gender, birthDate, heightCm, workoutGoal, level);
    }

    public void replaceSnapshot(
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal heightCm,
            WorkoutGoal workoutGoal,
            Level level) {
        validateRequired(nickname, profileImageUrl, gender, birthDate, heightCm, workoutGoal, level);
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
        this.gender = gender;
        this.birthDate = birthDate;
        this.heightCm = heightCm;
        this.workoutGoal = workoutGoal;
        this.level = level;
    }

    private static void validateRequired(
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal heightCm,
            WorkoutGoal workoutGoal,
            Level level) {
        if (nickname == null || nickname.isBlank()
                || profileImageUrl == null || profileImageUrl.isBlank()
                || gender == null || birthDate == null || heightCm == null
                || workoutGoal == null || level == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
