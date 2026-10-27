package com.fitset.core.domain.fixture.user;

import com.fitset.core.domain.user.Gender;
import com.fitset.core.domain.user.Level;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.WorkoutGoal;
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
        return new UserProfile(userId, nickname, PROFILE_IMAGE_URL, Gender.MALE,
                BIRTH_DATE, HEIGHT, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }
}
