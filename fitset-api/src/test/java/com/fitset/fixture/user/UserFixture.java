package com.fitset.fixture.user;

import com.fitset.user.domain.User;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static User user() {
        return User.create("kakao", "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
