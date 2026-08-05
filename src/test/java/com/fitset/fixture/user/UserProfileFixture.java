package com.fitset.fixture.user;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class UserProfileFixture {

    private UserProfileFixture() {}

    public static UserProfile persistProfile(EntityManager em, UUID userId) {
        UserProfile profile = UserProfile.create(userId, "헬창러", "https://cdn.fitset.app/profiles/p1.webp",
                Gender.MALE, LocalDate.of(1998, 3, 21), new BigDecimal("175.5"),
                WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
        em.persist(profile);

        em.flush();
        em.clear();
        return profile;
    }
}
