package com.fitset.fixture.user;

import com.fitset.auth.entity.SocialUserEntity;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.UserProfile;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class UserPersister {

    private UserPersister() {}

    public static UUID persistUser(EntityManager em) {
        SocialUserEntity user = UserFixture.userEntity();
        em.persist(user);

        em.flush();
        em.clear();
        return user.getId();
    }

    public static UserProfile persistProfile(EntityManager em, UUID userId) {
        return persistProfile(em, userId, UserProfileFixture.NICKNAME);
    }

    public static UserProfile persistProfile(EntityManager em, UUID userId, String nickname) {
        UserProfile entity = UserProfileFixture.profile(userId, nickname);
        em.persist(entity);

        em.flush();
        em.clear();

        return entity;
    }

    public static BodyWeightHistory persistBodyWeightHistory(
            EntityManager em,
            UUID userId,
            String weight,
            String measuredAt
    ) {
        BodyWeightHistory entity = BodyWeightHistoryFixture.bodyWeightHistory(userId, weight, measuredAt);
        em.persist(entity);

        em.flush();
        em.clear();

        return entity;
    }

    public static void persistAvoided(EntityManager em, UUID userId, UUID muscleId) {
        em.persist(new UserAvoidedMuscle(userId, muscleId));

        em.flush();
        em.clear();
    }
}
