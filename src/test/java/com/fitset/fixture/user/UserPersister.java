package com.fitset.fixture.user;

import com.fitset.auth.entity.SocialUserEntity;
import com.fitset.user.entity.UserAvoidedMuscleEntity;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.entity.BodyWeightHistoryEntity;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.entity.UserProfileEntity;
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
        UserProfileEntity entity = UserProfileFixture.profileEntity(userId, nickname);
        em.persist(entity);

        em.flush();
        em.clear();
        return new UserProfile(entity.getId(), entity.getUserId(), entity.getNickname(),
                entity.getProfileImageUrl(), entity.getGender(), entity.getBirthDate(),
                entity.getHeight(), entity.getWorkoutGoal(), entity.getLevel());
    }

    public static BodyWeightHistory persistBodyWeightHistory(
            EntityManager em,
            UUID userId,
            String weight,
            String measuredAt
    ) {
        BodyWeightHistoryEntity entity = BodyWeightHistoryFixture.bodyWeightHistoryEntity(userId, weight, measuredAt);
        em.persist(entity);

        em.flush();
        em.clear();
        return new BodyWeightHistory(entity.getId(), entity.getUserId(), entity.getWeight(), entity.getMeasuredAt());
    }

    public static void persistAvoided(EntityManager em, UUID userId, UUID muscleId) {
        em.persist(new UserAvoidedMuscleEntity(userId, muscleId));

        em.flush();
        em.clear();
    }
}
