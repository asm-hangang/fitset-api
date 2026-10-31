package com.fitset.fixture.user;

import com.fitset.domain.user.profile.Gender;
import com.fitset.domain.user.profile.Level;
import com.fitset.domain.user.profile.Nickname;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.WorkoutGoal;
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
        return new UserProfile(userId, new Nickname(nickname), PROFILE_IMAGE_URL, Gender.MALE,
                BIRTH_DATE, HEIGHT, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }
}
