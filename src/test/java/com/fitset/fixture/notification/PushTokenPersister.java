package com.fitset.fixture.notification;

import com.fitset.notification.domain.PushToken;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class PushTokenPersister {

    private PushTokenPersister() {}

    public static void persistPushToken(EntityManager em, UUID userId, String token) {
        em.persist(new PushToken(userId, token));

        em.flush();
        em.clear();
    }
}
