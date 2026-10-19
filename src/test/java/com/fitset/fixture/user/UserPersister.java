package com.fitset.fixture.user;

import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.domain.UserFavoriteExercise;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.UserSetting;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public final class UserPersister {

    private UserPersister() {}

    public static UUID persistUser(EntityManager em) {
        return persistUser(em, "tester@fitset.app");
    }

    public static UUID persistUser(EntityManager em, String email) {
        SocialUser user = UserFixture.userEntity(email);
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

    public static void persistFavoriteExercise(EntityManager em, UUID userId, UUID exerciseId) {
        em.persist(new UserFavoriteExercise(userId, exerciseId));

        em.flush();
        em.clear();
    }

    public static void persistSetting(EntityManager em, UUID userId) {
        em.persist(UserSetting.defaultOf(userId));

        em.flush();
        em.clear();
    }

    public static void persistRefreshToken(EntityManager em, UUID userId) {
        em.persist(new RefreshToken(userId, "refresh-" + userId, Instant.now().plus(30, ChronoUnit.DAYS)));

        em.flush();
        em.clear();
    }
}
