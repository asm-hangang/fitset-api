package com.fitset.fixture.user;

import com.fitset.exercise.domain.Muscle;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.domain.User;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.domain.UserProfile;
import jakarta.persistence.EntityManager;
import java.util.UUID;

/** 사용자 도메인(사용자·프로필·체중 기록·기피 근육) 영속화 전담. 픽스처가 만든 객체를 저장한다. */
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

    // 근육은 앞선 영속화에서 detach 됐을 수 있어 다시 붙인다.
    public static UserAvoidedMuscle persistAvoided(EntityManager em, UUID userId, Muscle muscle) {
        Muscle managed = em.find(Muscle.class, muscle.getId());

        UserAvoidedMuscle avoided = UserAvoidedMuscleFixture.avoided(userId, managed);
        em.persist(avoided);

        em.flush();
        em.clear();
        return avoided;
    }
}
