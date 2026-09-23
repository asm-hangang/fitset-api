package com.fitset.fixture.social;

import com.fitset.social.domain.Follow;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class FollowPersister {

    private FollowPersister() {}

    public static void persistFollow(EntityManager em, UUID followerId, UUID followeeId) {
        em.persist(new Follow(followerId, followeeId));

        em.flush();
        em.clear();
    }
}
