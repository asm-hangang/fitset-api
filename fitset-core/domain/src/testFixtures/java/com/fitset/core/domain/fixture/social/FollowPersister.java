package com.fitset.core.domain.fixture.social;

import com.fitset.core.domain.social.follow.Follow;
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
