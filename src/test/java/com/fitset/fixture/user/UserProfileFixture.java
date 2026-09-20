package com.fitset.fixture.user;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.entity.UserProfileEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class UserProfileFixture {

    public static final String NICKNAME = "헬창러";
    public static final String PROFILE_IMAGE_URL = "https://cdn.fitset.app/profiles/p1.webp";
    public static final LocalDate BIRTH_DATE = LocalDate.of(1998, 3, 21);
    public static final BigDecimal HEIGHT = new BigDecimal("175.5");

    private UserProfileFixture() {}

    public static UserProfile profile(UUID userId) {
        return profile(userId, NICKNAME);
    }

    public static UserProfile profile(UUID userId, String nickname) {
        return new UserProfile(UUID.randomUUID(), userId, nickname, PROFILE_IMAGE_URL, Gender.MALE,
                BIRTH_DATE, HEIGHT, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    public static NewUserProfile newProfile(UUID userId) {
        return newProfile(userId, NICKNAME);
    }

    public static NewUserProfile newProfile(UUID userId, String nickname) {
        return new NewUserProfile(userId, nickname, PROFILE_IMAGE_URL, Gender.MALE,
                BIRTH_DATE, HEIGHT, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    public static UserProfileEntity profileEntity(UUID userId) {
        return profileEntity(userId, NICKNAME);
    }

    public static UserProfileEntity profileEntity(UUID userId, String nickname) {
        return new UserProfileEntity(userId, nickname, PROFILE_IMAGE_URL, Gender.MALE,
                BIRTH_DATE, HEIGHT, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }
}
