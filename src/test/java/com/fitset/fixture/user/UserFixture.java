package com.fitset.fixture.user;

import com.fitset.user.domain.User;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static UUID persistUser(EntityManager em) {
        User user = User.create("kakao", "kakao-" + UUID.randomUUID(), "tester@fitset.app");
        em.persist(user);

        em.flush();
        em.clear();
        return user.getId();
    }
}
