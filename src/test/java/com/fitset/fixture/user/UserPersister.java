package com.fitset.fixture.user;

import com.fitset.auth.account.SocialUser;
import com.fitset.user.avoidedmuscle.domain.UserAvoidedMuscle;
import com.fitset.user.bodyweight.domain.BodyWeightHistory;
import com.fitset.user.profile.domain.UserProfile;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class UserPersister {

    private UserPersister() {}

    public static UUID persistUser(EntityManager em) {
        SocialUser user = UserFixture.user();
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

    public static BodyWeightHistory persistHistory(EntityManager em, UUID userId, String weightKg, String measuredAt) {
        BodyWeightHistory log = BodyWeightHistoryFixture.log(userId, weightKg, measuredAt);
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
