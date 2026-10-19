package com.fitset.fixture.auth;

import com.fitset.auth.domain.AdminAccount;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class AdminAccountPersister {

    private AdminAccountPersister() {}

    public static UUID persistAdmin(EntityManager em) {
        AdminAccount admin = AdminAccountFixture.admin();
        em.persist(admin);

        em.flush();
        em.clear();
        return admin.getId();
    }
}
