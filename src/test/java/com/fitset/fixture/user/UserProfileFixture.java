package com.fitset.fixture.user;

import com.fitset.user.profile.domain.Gender;
import com.fitset.user.profile.domain.Level;
import com.fitset.user.profile.domain.UserProfile;
import com.fitset.user.profile.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class UserProfileFixture {

    private UserProfileFixture() {}

    public static UserProfile profile(UUID userId) {
        return UserProfile.create(userId, "헬창러", "https://cdn.fitset.app/profiles/p1.webp", Gender.MALE,
                LocalDate.of(1998, 3, 21), new BigDecimal("175.5"), WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }
}
