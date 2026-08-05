package com.fitset.fixture.user;

import com.fitset.exercise.domain.Muscle;
import com.fitset.user.domain.UserAvoidedMuscle;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class UserAvoidedMuscleFixture {

    private UserAvoidedMuscleFixture() {}

    public static UserAvoidedMuscle persistAvoided(EntityManager em, UUID userId, Muscle muscle) {
        Muscle managed = em.find(Muscle.class, muscle.getId());

        UserAvoidedMuscle avoided = UserAvoidedMuscle.create(userId, managed);
        em.persist(avoided);

        em.flush();
        em.clear();
        return avoided;
    }
}
