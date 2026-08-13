package com.fitset.fixture.user;

import com.fitset.user.bodyweight.BodyWeightLog;
import com.fitset.user.User;
import com.fitset.user.avoidedmuscle.UserAvoidedMuscle;
import com.fitset.user.profile.UserProfile;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class UserPersister {

    private UserPersister() {}

    public static UUID persistUser(EntityManager em) {
        User user = UserFixture.user();
        em.persist(user);

        em.flush();
        em.clear();
        return user.getId();
    }

    public static UserProfile persistProfile(EntityManager em, UUID userId) {
        UserProfile profile = UserProfileFixture.profile(userId);
        em.persist(profile);

        em.flush();
        em.clear();
        return profile;
    }

    public static BodyWeightLog persistLog(EntityManager em, UUID userId, String weightKg, String measuredAt) {
        BodyWeightLog log = BodyWeightLogFixture.log(userId, weightKg, measuredAt);
        em.persist(log);

        em.flush();
        em.clear();
        return log;
    }

    public static UserAvoidedMuscle persistAvoided(EntityManager em, UUID userId, UUID muscleId) {
        UserAvoidedMuscle avoided = UserAvoidedMuscleFixture.avoided(userId, muscleId);
        em.persist(avoided);

        em.flush();
        em.clear();
        return avoided;
    }
}
