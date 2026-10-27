package com.fitset.api.fixture.auth;

import com.fitset.api.auth.usecase.input.ConsentInput;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class ConsentPersister {

    private ConsentPersister() {}

    public static void persistAllAgreed(EntityManager em, UUID userId) {
        persist(em, userId, ConsentFixture.allAgreed());
    }

    public static void persist(EntityManager em, UUID userId, ConsentInput request) {
        request.toConsents(userId).forEach(em::persist);

        em.flush();
        em.clear();
    }
}
