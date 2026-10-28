package com.fitset.core.domain.fixture.auth;

import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class ConsentPersister {

    private ConsentPersister() {}

    public static UUID persistConsent(EntityManager em, UUID userId, ConsentType type, boolean agreed, String version) {
        UserConsent consent = new UserConsent(userId, type, agreed, version);
        em.persist(consent);
        em.flush();
        em.clear();
        return consent.getId();
    }
}
