package com.fitset.fixture.auth;

import com.fitset.auth.dto.ConsentRequest;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class ConsentPersister {

    private ConsentPersister() {}

    public static void persistAllAgreed(EntityManager em, UUID userId) {
        persist(em, userId, ConsentFixture.allAgreed());
    }

    public static void persist(EntityManager em, UUID userId, ConsentRequest request) {
        request.toConsents(userId).forEach(em::persist);

        em.flush();
        em.clear();
    }
}
