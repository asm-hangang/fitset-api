package com.fitset.fixture.user;

import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.User;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static User user() {
        return User.create(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
