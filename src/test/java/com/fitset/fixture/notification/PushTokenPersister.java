package com.fitset.fixture.notification;

import com.fitset.notification.dto.RegisterPushTokenRequest;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class PushTokenPersister {

    private PushTokenPersister() {}

    public static void persistPushToken(EntityManager em, UUID userId, String token) {
        em.persist(new RegisterPushTokenRequest(token).toPushToken(userId));

        em.flush();
        em.clear();
    }
}
